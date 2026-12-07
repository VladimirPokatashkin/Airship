package io.airship.airship.dto;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

public record MediaDto(
		Resource resource,
		String name,
		String description,
		MediaType contentType
) {}