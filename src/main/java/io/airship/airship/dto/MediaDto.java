package io.airship.airship.dto;

import org.springframework.core.io.Resource;

public record MediaDto(
		Resource resource,
		String name,
		String description,
		String contentType
) {}