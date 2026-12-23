package ru.skypro.homework.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.persistence.EntityNotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Service
public class ImageStorageService {

    private static final String IMAGE_URL_PREFIX = "/images/";
    private static final MediaType IMAGE_WEBP = MediaType.parseMediaType("image/webp");

    private final Path uploadDirectory;

    public ImageStorageService(@Value("${app.upload-dir:uploads}") String uploadDirectory) {
        this.uploadDirectory = Paths.get(uploadDirectory).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() {
        try {
            Files.createDirectories(uploadDirectory);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create upload directory", e);
        }
    }

    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }
        String extension = extensionOf(file);
        String filename = UUID.randomUUID() + extension;
        Path target = uploadDirectory.resolve(filename).normalize();
        if (!target.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid image filename");
        }
        try {
            Files.createDirectories(uploadDirectory);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save image", e);
        }
        return IMAGE_URL_PREFIX + filename;
    }

    public StoredImage load(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new EntityNotFoundException("Image not found");
        }
        Path file = uploadDirectory.resolve(filename).normalize();
        if (!file.startsWith(uploadDirectory) || !Files.isRegularFile(file)) {
            throw new EntityNotFoundException("Image not found: " + filename);
        }
        try {
            return new StoredImage(Files.readAllBytes(file), mediaTypeOf(filename));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read image", e);
        }
    }

    public void delete(String imagePath) {
        if (imagePath == null || !imagePath.startsWith(IMAGE_URL_PREFIX)) {
            return;
        }
        String filename = imagePath.substring(IMAGE_URL_PREFIX.length());
        Path target = uploadDirectory.resolve(filename).normalize();
        if (!target.startsWith(uploadDirectory)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not delete image", e);
        }
    }

    public Path getUploadDirectory() {
        return uploadDirectory;
    }

    private String extensionOf(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename != null) {
            String lowerName = originalFilename.toLowerCase(Locale.ROOT);
            int dotIndex = lowerName.lastIndexOf('.');
            if (dotIndex >= 0 && dotIndex < lowerName.length() - 1) {
                String extension = lowerName.substring(dotIndex);
                if (extension.matches("\\.[a-z0-9]{1,10}")) {
                    return extension;
                }
            }
        }
        String contentType = file.getContentType();
        if (contentType == null) {
            return ".bin";
        }
        switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/png":
                return ".png";
            case "image/jpeg":
            case "image/jpg":
                return ".jpg";
            case "image/gif":
                return ".gif";
            case "image/webp":
                return ".webp";
            case "image/bmp":
                return ".bmp";
            default:
                return ".bin";
        }
    }

    private MediaType mediaTypeOf(String filename) {
        String lowerName = filename.toLowerCase(Locale.ROOT);
        if (lowerName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }
        if (lowerName.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }
        if (lowerName.endsWith(".webp")) {
            return IMAGE_WEBP;
        }
        if (lowerName.endsWith(".bmp")) {
            return MediaType.parseMediaType("image/bmp");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    public static class StoredImage {

        private final byte[] content;
        private final MediaType contentType;

        public StoredImage(byte[] content, MediaType contentType) {
            this.content = content;
            this.contentType = contentType;
        }

        public byte[] getContent() {
            return content;
        }

        public MediaType getContentType() {
            return contentType;
        }
    }
}
