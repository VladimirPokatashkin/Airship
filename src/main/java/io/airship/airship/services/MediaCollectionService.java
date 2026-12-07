package io.airship.airship.services;

import io.airship.airship.dto.MediaCollectionDto;
import io.airship.airship.entities.Media;
import io.airship.airship.entities.MediaCollection;
import io.airship.airship.exceptions.MediaCollectionNotFoundException;
import io.airship.airship.repositories.MediaCollectionRepository;
import io.airship.airship.repositories.MediaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.HashSet;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class MediaCollectionService {
	private MediaCollectionRepository collectionRepository;
	private MediaRepository mediaRepository;


	private MediaCollectionDto mapToDto(MediaCollection collection) {
		var mediaIds = collection.getMedia()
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

	private MediaCollection mapToEntity(MediaCollectionDto dto) {
		var collection = new MediaCollection();
		collection.setName(dto.name());
		collection.setDescription(dto.description());
		collection.setMedia(new HashSet<>(mediaRepository.findAllById(dto.mediaIds())));
		return collection;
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
}