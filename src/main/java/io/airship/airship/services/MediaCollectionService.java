package io.airship.airship.services;

import io.airship.airship.dto.MediaCollectionDto;
import io.airship.airship.dto.MediaCollectionSummaryDto;
import io.airship.airship.dto.MediaMetaDto;
import io.airship.airship.entities.Media;
import io.airship.airship.entities.MediaCollection;
import io.airship.airship.exceptions.MediaCollectionNotFoundException;
import io.airship.airship.exceptions.MediaNotFoundException;
import io.airship.airship.repositories.MediaCollectionRepository;
import io.airship.airship.repositories.MediaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class MediaCollectionService {
	private MediaCollectionRepository collectionRepository;
	private MediaRepository mediaRepository;


	private MediaCollectionDto mapToDto(MediaCollection collection) {
		var mediaIds = collection.getContent()
				.stream()
				.map(Media::getId)
				.collect(Collectors.toSet()
		);

		return new MediaCollectionDto(
				collection.getName(),
				collection.getDescription(),
				mediaIds
		);
	}

	private MediaMetaDto mapToMetaDto(Media media) {
		return new MediaMetaDto(
				media.getId(),
				media.getName(),
				media.getType().contentType.toString()
		);
	}

	private MediaCollection mapToEntity(MediaCollectionDto dto) {
		var collection = new MediaCollection();
		collection.setName(dto.name());
		collection.setDescription(dto.description());
		collection.setContent(new HashSet<>(mediaRepository.findAllById(dto.mediaIds())));
		return collection;
	}


	public List<MediaCollectionSummaryDto> list() {
		return collectionRepository.findAll(Sort.by("name", "id")).stream()
				.map(collection -> new MediaCollectionSummaryDto(collection.getId(), collection.getName()))
				.toList();
	}

	public MediaCollectionDto findById(Long id) {
		var collection = collectionRepository
				.findById(id)
				.orElseThrow(() -> new MediaCollectionNotFoundException(id));

		return mapToDto(collection);
	}

	@Transactional
	public void save(MediaCollectionDto dto) {
		collectionRepository.save(mapToEntity(dto));
	}

	@Transactional
	public void delete(Long id) {
		collectionRepository.deleteById(id);
	}

	@Transactional
	public void update(Long id, MediaCollectionDto dto) {
		var collection = collectionRepository
				.findById(id)
				.orElseThrow(() -> new MediaCollectionNotFoundException(id));

		collection.setName(dto.name());
		collection.setDescription(dto.description());
	}

	@Transactional
	public void addMedia(Long collectionId, Long mediaId) {
		var collection =  collectionRepository
				.findById(collectionId)
				.orElseThrow(() -> new MediaCollectionNotFoundException(collectionId));

		var media = mediaRepository
				.findById(mediaId)
				.orElseThrow(() -> new MediaNotFoundException(mediaId));

		collection.put(media);
	}

	@Transactional
	public void deleteMedia(Long collectionId, Long mediaId) {
		var collection =  collectionRepository
				.findById(collectionId)
				.orElseThrow(() -> new MediaCollectionNotFoundException(collectionId));

		var media = mediaRepository
				.findById(mediaId)
				.orElseThrow(() -> new MediaNotFoundException(mediaId));

		if (!collection.contains(media)) {
			throw new MediaNotFoundException(mediaId);
		}

		collection.delete(media);
	}

	public Page<MediaMetaDto> findAll(Long collectionId, Pageable pageable) {
		if (!collectionRepository.existsById(collectionId)) {
			throw new MediaCollectionNotFoundException(collectionId);
		}

		return mediaRepository.findAllByCollectionId(collectionId, pageable)
				.map(this::mapToMetaDto);
	}
}
