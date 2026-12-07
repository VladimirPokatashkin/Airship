package io.airship.airship.controllers;

import io.airship.airship.dto.MediaCollectionDto;
import io.airship.airship.services.MediaCollectionService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/media/collection")
@AllArgsConstructor
public class MediaCollectionController {
	private MediaCollectionService service;

	@GetMapping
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
}