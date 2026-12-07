package io.airship.airship.exceptions;

public class MediaNotFoundException extends RuntimeException {
	public MediaNotFoundException(Long id) {
		super("could not find media with id " + id + ".");
	}

	public MediaNotFoundException(String name) {
		super("could not find media with name " + name + ".");
	}
}