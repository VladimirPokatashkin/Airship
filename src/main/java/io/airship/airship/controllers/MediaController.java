package io.airship.airship.controllers;

import io.airship.airship.dto.SaveMediaRequest;
import io.airship.airship.services.MediaService;
import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/media")
@AllArgsConstructor
public class MediaController {
	private MediaService mediaService;

	@GetMapping
    public ResponseEntity<Resource> findById(@RequestParam long id) {
		var dto = mediaService.getById(id);

		return ResponseEntity
				.ok()
				.contentType(MediaType.parseMediaType(dto.contentType()))
				.body(dto.resource());
	}

	@PostMapping(consumes = "multipart/form-data")
	public void save(@ModelAttribute SaveMediaRequest request) {
		mediaService.save(request);
	}
}