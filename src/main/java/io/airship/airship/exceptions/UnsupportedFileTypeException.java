package io.airship.airship.exceptions;

public class UnsupportedFileTypeException extends RuntimeException {
	public UnsupportedFileTypeException(String contentType) {
		super("invalid file type: " + contentType + ".");
	}
}