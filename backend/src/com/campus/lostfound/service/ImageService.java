package com.campus.lostfound.service;

import com.campus.lostfound.config.AppConfig;
import com.campus.lostfound.model.ItemImage;
import com.campus.lostfound.repository.ImageRepository;
import com.campus.lostfound.util.SecurityUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Handles uploaded item photographs (validation, file persistence in uploads/, and metadata records).
 */
public class ImageService {

    private static final Set<String> ALLOWED_MIME = Set.of(
        "image/png", "image/jpeg", "image/jpg", "image/webp", "image/gif", "image/svg+xml"
    );

    private final ImageRepository imageRepo;

    public ImageService(ImageRepository imageRepo) {
        this.imageRepo = imageRepo;
    }

    public ItemImage uploadBase64Image(String base64OrDataUrl, String originalFileName, String mimeType, String userId) {
        if (base64OrDataUrl == null || base64OrDataUrl.isBlank()) {
            throw new IllegalArgumentException("Image data is required.");
        }

        String resolvedMime = mimeType;
        String base64Data = base64OrDataUrl.trim();
        if (base64Data.startsWith("data:")) {
            int commaIdx = base64Data.indexOf(',');
            if (commaIdx < 0) throw new IllegalArgumentException("Malformed image data URL.");
            String header = base64Data.substring(5, commaIdx);
            String[] parts = header.split(";");
            if (parts.length > 0 && !parts[0].isBlank()) {
                resolvedMime = parts[0].trim().toLowerCase();
            }
            base64Data = base64Data.substring(commaIdx + 1);
        }

        if (resolvedMime == null || !ALLOWED_MIME.contains(resolvedMime.toLowerCase())) {
            throw new IllegalArgumentException("Unsupported image format. Please upload PNG, JPG, WEBP, GIF, or SVG.");
        }

        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64Data);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid Base64 image payload.");
        }

        if (bytes.length == 0) {
            throw new IllegalArgumentException("Uploaded image file is empty.");
        }
        if (bytes.length > AppConfig.MAX_UPLOAD_BYTES) {
            throw new IllegalArgumentException("Image exceeds maximum allowed size of 5 MB.");
        }

        String id = SecurityUtil.newId("img");
        String safeName = SecurityUtil.sanitizeFilename(originalFileName);
        String ext = extensionForMime(resolvedMime);
        if (!safeName.contains(".")) {
            safeName = safeName + ext;
        }
        String storedFileName = id + "_" + safeName;

        try {
            Files.createDirectories(AppConfig.UPLOADS_DIR);
            Path target = AppConfig.UPLOADS_DIR.resolve(storedFileName);
            Files.write(target, bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded image on disk.", e);
        }

        ItemImage img = new ItemImage(
            id,
            null,
            safeName,
            "/uploads/" + storedFileName,
            resolvedMime,
            bytes.length,
            userId,
            SecurityUtil.nowTimestamp()
        );
        return imageRepo.save(img);
    }

    public void linkImageToItem(String imageId, String itemId) {
        if (imageId == null || imageId.isBlank()) return;
        imageRepo.findById(imageId).ifPresent(img -> {
            img.setItemId(itemId);
            imageRepo.save(img);
        });
    }

    public Optional<ItemImage> findById(String id) {
        return imageRepo.findById(id);
    }

    public Optional<ItemImage> findByItemId(String itemId) {
        return imageRepo.findByItemId(itemId);
    }

    private String extensionForMime(String mime) {
        return switch (mime.toLowerCase()) {
            case "image/jpeg", "image/jpg" -> ".jpg";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            case "image/svg+xml" -> ".svg";
            default -> ".png";
        };
    }
}
