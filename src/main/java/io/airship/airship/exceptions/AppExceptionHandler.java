package io.airship.airship.exceptions;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class AppExceptionHandler {
	@ExceptionHandler(MediaNotFoundException.class)
	public ResponseEntity<Void> handleMediaNotFoundException(MediaNotFoundException e) {
		log.error(e.getMessage(), e);
		return ResponseEntity.notFound().build();
	}

	@ExceptionHandler(MediaCollectionNotFoundException.class)
	public ResponseEntity<Void> handleMediaCollectionNotFoundException(MediaCollectionNotFoundException e) {
		log.error(e.getMessage(), e);
		return ResponseEntity.notFound().build();
	}

	@ExceptionHandler(UnsupportedFileTypeException.class)
	public ResponseEntity<Void> handleUnsupportedFileTypeException(UnsupportedFileTypeException e) {
		log.error(e.getMessage(), e);
		return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
	}

	@ExceptionHandler(InvalidUploadException.class)
	public ResponseEntity<Void> handleInvalidUploadException(InvalidUploadException e) {
		log.error(e.getMessage(), e);
		return ResponseEntity.badRequest().build();
	}

	@ExceptionHandler(BadFileSaveException.class)
	public ResponseEntity<Void> handleBadFileSaveException(BadFileSaveException e) {
		log.error(e.getMessage(), e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	}

	@ExceptionHandler(BadFileDeleteException.class)
	public ResponseEntity<Void> handleBadFileDeleteException(BadFileDeleteException e) {
		log.error(e.getMessage(), e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	}

	@ExceptionHandler(IllegalStateException.class)
	public ResponseEntity<Void> handleIllegalStateException(IllegalStateException e) {
		log.error(e.getMessage(), e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	}
}