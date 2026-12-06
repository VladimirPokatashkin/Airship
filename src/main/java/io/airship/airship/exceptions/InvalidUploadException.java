package io.airship.airship.exceptions;

public class InvalidUploadException extends RuntimeException {
	public InvalidUploadException(String message) {
		super(message);
	}
}