package io.airship.airship.dto;

import org.springframework.web.multipart.MultipartFile;

public record SaveMediaRequest(
		String name,
		String description,
		MultipartFile file
) {}