package io.airship.airship.services;

import io.airship.airship.dto.MediaDetailsDto;
import io.airship.airship.dto.MediaDto;
import io.airship.airship.dto.MediaMetaDto;
import io.airship.airship.dto.SaveMediaRequest;
import io.airship.airship.dto.UpdateMediaRequest;
import io.airship.airship.entities.Media;
import io.airship.airship.entities.MediaDataType;
import io.airship.airship.exceptions.*;
import io.airship.airship.repositories.MediaCollectionRepository;
import io.airship.airship.repositories.MediaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
@Slf4j
public class MediaService {
	private static final Tika TIKA = new Tika();
	private static final Pattern SEARCH_WORD = Pattern.compile("[\\p{L}\\p{Nd}]+");
    private MediaRepository repository;
	private MediaCollectionRepository collectionRepository;
	private StorageService storageService;



	private MediaDto mapToDto(Media media) {
		try {
			var resource = storageService.get(media.getPath());

			return new MediaDto(
					resource,
					media.getName(),
					media.getDescription(),
					media.getType().contentType
			);
		} catch (FileNotFoundException e) {
			throw new MediaNotFoundException(media.getId());
		}
	}

	private MediaMetaDto mapToMetaDto(Media media) {
		return new MediaMetaDto(
				media.getId(),
				media.getName(),
				media.getType().contentType.toString()
		);
	}


	private static MediaDataType defineType(MultipartFile file) throws IOException {
		if (file == null || file.isEmpty()) {
			throw new InvalidUploadException("file doesn't exist or empty.");
		}

		String contentType;
		try(var input = new BufferedInputStream(file.getInputStream())) {
			contentType = TIKA.detect(input);
			// Tika can report the generic QuickTime container even when ftyp declares MP4 compatibility.
			if (contentType.equals("video/quicktime") && hasMp4Brand(input)) {
				return MediaDataType.MP4;
			}
		}

		for (var type : MediaDataType.values()) {
			if (type.contentType.toString().equals(contentType)) {
				return type;
			}
		}

		throw new UnsupportedFileTypeException(contentType);
	}

	private static boolean hasMp4Brand(BufferedInputStream input) throws IOException {
		var header = ByteBuffer.wrap(input.readNBytes(4096));
		if (header.remaining() < 16) {
			return false;
		}
		long boxSize = Integer.toUnsignedLong(header.getInt());
		if (header.getInt() != 0x66747970 || boxSize < 16) { // ftyp
			return false;
		}
		int majorBrand = header.getInt();
		if (isMp4Brand(majorBrand)) {
			return true;
		}
		header.getInt(); // Minor version follows the major brand.
		while (header.position() + Integer.BYTES <= Math.min(boxSize, header.limit())) {
			if (isMp4Brand(header.getInt())) {
				return true;
			}
		}
		return false;
	}

	private static boolean isMp4Brand(int brand) {
		return brand == 0x6d703431 || brand == 0x6d703432; // mp41 or mp42
	}


	private Media findEntity(Long id) {
		return repository
				.findById(id)
				.orElseThrow(() -> new MediaNotFoundException(id));
	}

	public MediaDto findById(Long id) {
		return mapToDto(findEntity(id));
	}

	public MediaDetailsDto getMetadata(long id) {
		var media = findEntity(id);
		return new MediaDetailsDto(
				media.getName(),
				media.getDescription(),
				media.getType().contentType.toString(),
				collectionRepository.findIdsContainingMedia(id)
		);
	}

	@Transactional
	public void save(SaveMediaRequest request) {
		var file = request.file();
		var media = new Media();
		media.setName(request.name());
		media.setDescription(request.description());

		String fileName;

		try {
			var type = defineType(file);
			if (type.contentType.getType().equals("image") && file.getSize() > 20L * 1024 * 1024) {
				throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "image exceeds 20 MB");
			}
			media.setType(type);
			if (!TransactionSynchronizationManager.isActualTransactionActive()
					|| !TransactionSynchronizationManager.isSynchronizationActive()) {
				throw new IllegalStateException("saving media requires an active transaction.");
			}
			fileName = storageService.put(file, type.extension);
		} catch (IOException e) {
			throw new BadFileSaveException(e, media.getName());
		}

		registerDeleteOnRollback(fileName);
		media.setPath(fileName);
		repository.save(media);
	}

	@Transactional
	public void update(Long id, UpdateMediaRequest request) {
		var media = findEntity(id);

		media.setName(request.name());
		media.setDescription(request.description());
	}

    public Page<MediaMetaDto> findAll(Pageable pageable) {
		return repository.findAll(pageable).map(this::mapToMetaDto);
	}

	public Page<MediaMetaDto> search(String query, Long collectionId, Pageable pageable) {
		if (collectionId != null && !collectionRepository.existsById(collectionId)) {
			throw new MediaCollectionNotFoundException(collectionId);
		}
		String escapedQuery = query.replace("!", "!!").replace("%", "!%").replace("_", "!_");
		String pattern = "%" + escapedQuery + "%";
		String prefixQuery = SEARCH_WORD.matcher(query).results()
				.map(MatchResult::group)
				.map(word -> word + ":*")
				.collect(Collectors.joining(" & "));
		return repository.search(query, pattern, prefixQuery, collectionId, pageable).map(this::mapToMetaDto);
	}

	@Transactional
	public void deleteById(Long id) {
		var media = findEntity(id);
		var path = media.getPath();
		repository.removeCollectionMemberships(id);
		repository.delete(media);
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				try {
					storageService.delete(path);
				} catch (IOException e) {
					throw new BadFileDeleteException(e.getMessage(), path);
				}
			}
		});
	}

	private void registerDeleteOnRollback(String key) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_ROLLED_BACK) {
					try {
						storageService.delete(key);
					} catch (IOException | RuntimeException failure) {
						log.error("could not delete media file {} after rollback", key, failure);
					}
				}
			}
		});
	}
}
