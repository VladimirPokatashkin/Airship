package io.airship.airship.exceptions;

import java.io.IOException;

public class BadFileSaveException extends RuntimeException {
	public BadFileSaveException(IOException cause, String name) {
		super("could not save media \"" + name + "\": " + cause, cause);
	}
}
