package io.airship.airship.controllers;

import io.airship.airship.dto.MediaDetailsDto;
import io.airship.airship.dto.MediaDto;
import io.airship.airship.dto.MediaMetaDto;
import io.airship.airship.dto.SaveMediaRequest;
import io.airship.airship.dto.UpdateMediaRequest;
import io.airship.airship.services.MediaService;
import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/media")
@AllArgsConstructor
public class MediaController {
	private MediaService service;

	private ResponseEntity<Resource> response(MediaDto dto) {
		return ResponseEntity
				.ok()
				.contentType(dto.contentType())
				.body(dto.resource());
	}

	@GetMapping(params = "id")
	public ResponseEntity<Resource> findById(@RequestParam long id) {
		return response(service.findById(id));
	}

	@GetMapping(params = "!id")
	public PagedModel<MediaMetaDto> getGallery(
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
	) {
		return new PagedModel<>(service.findAll(pageable));
	}

	@GetMapping("/metadata")
	public MediaDetailsDto getMetadata(@RequestParam long id) {
		return service.getMetadata(id);
	}

	@GetMapping("/search")
	public PagedModel<MediaMetaDto> search(
			@RequestParam String query,
			@RequestParam(required = false) Long collectionId,
			@PageableDefault(size = 20) Pageable pageable
	) {
		if (query.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "search query must not be blank.");
		}

		var pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
		return new PagedModel<>(service.search(query.strip(), collectionId, pageRequest));
	}

	@PatchMapping
	public ResponseEntity<Void> update(
			@RequestParam Long id,
			@RequestBody UpdateMediaRequest request
	) {
		service.update(id, request);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping(params = "id")
	public ResponseEntity<Void> deleteById(@RequestParam Long id) {
		service.deleteById(id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping(consumes = "multipart/form-data")
	public ResponseEntity<Void> save(@ModelAttribute SaveMediaRequest request) {
		service.save(request);
		return ResponseEntity.noContent().build();
	}
}
