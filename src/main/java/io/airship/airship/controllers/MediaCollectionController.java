package io.airship.airship.controllers;

import io.airship.airship.dto.MediaCollectionDto;
import io.airship.airship.dto.MediaCollectionSummaryDto;
import io.airship.airship.dto.MediaMetaDto;
import io.airship.airship.services.MediaCollectionService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/collections")
@AllArgsConstructor
public class MediaCollectionController {
	private MediaCollectionService service;

	@GetMapping(params = "!id")
	public List<MediaCollectionSummaryDto> list() {
		return service.list();
	}

	@GetMapping(params = "id")
	public MediaCollectionDto findById(@RequestParam("id") Long id) {
		return service.findById(id);
	}

	@PostMapping
	public ResponseEntity<Void> create(@RequestBody MediaCollectionDto dto) {
		service.save(dto);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping
	public ResponseEntity<Void> delete(@RequestParam("id") Long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/id")
	public ResponseEntity<Void> update(
			@RequestParam Long id,
			@RequestBody MediaCollectionDto dto
	) {
		service.update(id, dto);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/{collectionId}/media/{mediaId}")
	public ResponseEntity<Void> addMedia(
			@PathVariable Long collectionId,
			@PathVariable Long mediaId
	) {
    	service.addMedia(collectionId, mediaId);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{collectionId}/media/{mediaId}")
	public ResponseEntity<Void> deleteMedia(
			@PathVariable Long collectionId,
			@PathVariable Long mediaId
	) {
		service.deleteMedia(collectionId, mediaId);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/{collectionId}/media")
	public PagedModel<MediaMetaDto> findAll(
			@PathVariable Long collectionId,
			@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
	) {
		return new PagedModel<>(service.findAll(collectionId, pageable));
	}
}
