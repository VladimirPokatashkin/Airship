package io.airship.airship.entities;

public enum MediaDataType {
	JPG(".jpg", "image/jpeg"),
	PNG(".png", "image/png"),
	GIF(".gif", "image/gif"),
	MP4(".mp4",  "video/mp4"),;

	public final String extension;
	public final String contentType;

	MediaDataType(String extension, String contentType) {
		this.extension = extension;
		this.contentType = contentType;
	}
}