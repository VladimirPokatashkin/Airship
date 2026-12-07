package io.airship.airship.exceptions;

public class BadFileDeleteException extends RuntimeException {
	public BadFileDeleteException(String message, String path) {
		super("could not delete file " + path + ": " + message);
	}
}