package io.airship.airship.controllers;

import io.airship.airship.dto.MediaDto;
import io.airship.airship.dto.MediaMetaDto;
import io.airship.airship.dto.SaveMediaRequest;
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
	private MediaService mediaService;

	private ResponseEntity<Resource> response(MediaDto dto) {
		return ResponseEntity
				.ok()
				.contentType(dto.contentType())
				.body(dto.resource());
	}

	@GetMapping(params = "id")
    public ResponseEntity<Resource> findById(@RequestParam long id) {
		return response(mediaService.findById(id));
	}

	@GetMapping(params = "!id")
	public PagedModel<MediaMetaDto> getGallery(
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
	) {
    	return new PagedModel<>(mediaService.findAll(pageable));
	}

	@GetMapping("/search")
	public PagedModel<MediaMetaDto> search(
			@RequestParam String query,
			@PageableDefault(size = 20) Pageable pageable
	) {
		if (query.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "search query must not be blank.");
		}

		var pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
		return new PagedModel<>(mediaService.search(query.strip(), pageRequest));
	}

	@DeleteMapping(params = "id")
	public ResponseEntity<Void> deleteById(@RequestParam Long id) {
		mediaService.deleteById(id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping(consumes = "multipart/form-data")
	public ResponseEntity<Void> save(@ModelAttribute SaveMediaRequest request) {
		mediaService.save(request);
		return ResponseEntity.noContent().build();
	}
}
