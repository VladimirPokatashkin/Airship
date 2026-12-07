package io.airship.airship.services;

import io.airship.airship.dto.MediaDto;
import io.airship.airship.dto.MediaMetaDto;
import io.airship.airship.dto.SaveMediaRequest;
import io.airship.airship.entities.Media;
import io.airship.airship.entities.MediaDataType;
import io.airship.airship.exceptions.*;
import io.airship.airship.repositories.MediaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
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
		}

		for (var type : MediaDataType.values()) {
			if (type.contentType.toString().equals(contentType)) {
				return type;
			}
		}

		throw new UnsupportedFileTypeException(contentType);
	}


	public MediaDto findById(Long id) {
		Media media = repository
				.findById(id)
				.orElseThrow(() -> new MediaNotFoundException(id));

		return mapToDto(media);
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

	public MediaDto findByName(String name) {
		Media media = repository
				.findByName(name)
				.orElseThrow(() -> new MediaNotFoundException(name));

		return mapToDto(media);
	}

    public Page<MediaMetaDto> findAll(Pageable pageable) {
		return repository.findAll(pageable).map(this::mapToMetaDto);
	}

	public Page<MediaMetaDto> searchByName(String name, Pageable pageable) {
		String escapedName = name.replace("!", "!!").replace("%", "!%").replace("_", "!_");
		String pattern = "%" + escapedName + "%";
		String prefixQuery = SEARCH_WORD.matcher(name).results()
				.map(MatchResult::group)
				.map(word -> word + ":*")
				.collect(Collectors.joining(" & "));
		return repository.searchByName(name, pattern, prefixQuery, pageable).map(this::mapToMetaDto);
	}

	public void deleteById(Long id) {
		var media = repository
				.findById(id)
				.orElseThrow(() -> new MediaNotFoundException(id));

		repository.deleteById(id);
		try {
			storageService.delete(media.getPath());
		} catch (IOException e) {
			throw new BadFileDeleteException(e.getMessage(), media.getPath());
		}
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
