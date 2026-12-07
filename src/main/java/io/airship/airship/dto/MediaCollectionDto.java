package io.airship.airship.dto;

import java.util.Set;

public record MediaCollectionDto(
		String name,
		String description,
		Set<Long> mediaIds
) {}