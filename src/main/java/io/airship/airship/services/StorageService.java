package io.airship.airship.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class StorageService {
	private static final Pattern STORAGE_KEY = Pattern.compile(
			"[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\.[a-z0-9]+"
	);

	private final Path root;

	public StorageService(@Value("${airship.storage.root}") String root) {
		this.root = Path.of(root);
	}

	public Resource get(String key) throws FileNotFoundException {
		Path file = resolveKey(key);

		if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
			throw new FileNotFoundException("file \"" + key + "\" not found.");
		}

		return new FileSystemResource(file);
	}

	public String put(MultipartFile file, String extension) throws IOException {
		String key = UUID.randomUUID() + extension;
		Path destination = resolveKey(key);
		Files.createDirectories(root);
		Path temp = Files.createTempFile(root, ".upload-", ".part");

		try {
			try (InputStream input = file.getInputStream()) {
				Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
			}
			Files.move(temp, destination, StandardCopyOption.ATOMIC_MOVE);
			return key;
		} catch (IOException | RuntimeException failure) {
			try {
				Files.deleteIfExists(temp);
			} catch (IOException | RuntimeException cleanupFailure) {
				failure.addSuppressed(cleanupFailure);
			}
			throw failure;
		}
	}

	public void delete(String key) throws IOException {
		Files.deleteIfExists(resolveKey(key));
	}

	private Path resolveKey(String key) {
		if (key == null || !STORAGE_KEY.matcher(key).matches()) {
			throw new IllegalArgumentException("invalid storage key");
		}
		return root.resolve(key);
	}
}
