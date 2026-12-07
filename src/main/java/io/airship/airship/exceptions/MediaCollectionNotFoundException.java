package io.airship.airship.exceptions;

public class MediaCollectionNotFoundException extends RuntimeException {
	public MediaCollectionNotFoundException(Long id) {
		super("could not find media collection with id " + id + ".");
	}
}