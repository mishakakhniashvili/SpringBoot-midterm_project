package com.example.carshop.service;

import com.example.carshop.config.StorageProperties;
import com.example.carshop.dto.PhotoPayload;
import com.example.carshop.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class PhotoStorageService {
    private static final Map<String, String> TYPES = Map.of("image/png", "png", "image/jpeg", "jpg");
    private final Path directory;

    public PhotoStorageService(StorageProperties properties) throws IOException {
        directory = properties.directory();
        Files.createDirectories(directory);
    }

    public String store(PhotoPayload photo) {
        byte[] bytes = photo.data();
        if (bytes == null || bytes.length == 0) throw ApiException.badRequest("Photo is required");
        if (bytes.length > PhotoPayload.MAX_BYTES) throw ApiException.badRequest("Photo must be at most 5 MB");
        String extension = photo.contentType() == null ? null : TYPES.get(photo.contentType());
        if (extension == null) throw ApiException.badRequest("Only JPEG and PNG photos are accepted");

        validateImage(bytes, extension.equals("jpg") ? "jpeg" : "png");
        Path path = directory.resolve(UUID.randomUUID() + "." + extension);
        boolean created = false;
        try (var output = Files.newOutputStream(path, StandardOpenOption.CREATE_NEW)) {
            created = true;
            output.write(bytes);
        } catch (IOException ex) {
            if (created) deleteQuietly(path);
            throw new UncheckedIOException("Could not store photo", ex);
        }

        // Database rollback must not leave a new orphan file behind.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) deleteQuietly(path);
                }
            });
        }
        return path.getFileName().toString();
    }

    private void validateImage(byte[] bytes, String expectedFormat) {
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw ApiException.badRequest("File is not a readable image");
            var reader = readers.next();
            try {
                reader.setInput(input);
                if (!expectedFormat.equals(reader.getFormatName().toLowerCase(Locale.ROOT))) {
                    throw ApiException.badRequest("Image contents do not match content type");
                }
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 20_000_000) {
                    throw ApiException.badRequest("Image must be at most 20 megapixels");
                }
                if (reader.read(0) == null) throw ApiException.badRequest("Invalid image");
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw ApiException.badRequest("Could not read photo");
        }
    }

    public PhotoPayload load(String filename) {
        Path path = resolve(filename);
        String contentType = filename.endsWith(".png") ? "image/png" : "image/jpeg";
        try {
            return new PhotoPayload(contentType, Files.readAllBytes(path));
        } catch (NoSuchFileException ex) {
            throw ApiException.notFound("Photo");
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not read stored photo", ex);
        }
    }
    public void deleteAfterCommit(String filename) {
        if (filename == null) return;
        Path path = resolve(filename);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { deleteQuietly(path); }
        });
    }
    private Path resolve(String filename) {
        if (filename == null) throw ApiException.notFound("Photo");
        Path path = directory.resolve(filename).normalize();
        if (!path.getParent().equals(directory)) throw ApiException.badRequest("Invalid photo path");
        return path;
    }
    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Could not delete photo {}", path, ex);
        }
    }
}
