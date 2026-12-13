package io.airship.airship.dto;

import java.util.List;

public record MediaDetailsDto(
		String name,
		String description,
		String contentType,
		List<Long> collectionIds
) {}