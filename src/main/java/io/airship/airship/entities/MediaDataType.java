package io.airship.airship.entities;

import org.springframework.http.MediaType;

public enum MediaDataType {
	JPG(".jpg", MediaType.IMAGE_JPEG),
	PNG(".png", MediaType.IMAGE_PNG),
	GIF(".gif", MediaType.IMAGE_GIF),
	MP4(".mp4",  new MediaType("video", "mp4"));

	public final String extension;
	public final MediaType contentType;

	MediaDataType(String extension, MediaType contentType) {
		this.extension = extension;
		this.contentType = contentType;
	}
}