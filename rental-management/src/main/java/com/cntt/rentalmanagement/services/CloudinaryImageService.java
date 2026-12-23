package com.cntt.rentalmanagement.services;

import com.cloudinary.Cloudinary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CloudinaryImageService {
    private static final Set<String> TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final int MAX_BYTES = 10 * 1024 * 1024;
    private final Cloudinary cloudinary;
    private final Tika tika = new Tika();

    public String uploadRoomPhoto(MultipartFile file) {
        return upload(file, "nhatro/rooms/");
    }

    public String uploadAvatar(MultipartFile file) {
        return upload(file, "nhatro/avatars/");
    }

    private String upload(MultipartFile file, String folder) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ảnh phải có dung lượng từ 1 byte đến 10 MB.");
        }
        if (!StringUtils.hasText(cloudinary.config.cloudName) || !StringUtils.hasText(cloudinary.config.apiKey)
                || !StringUtils.hasText(cloudinary.config.apiSecret)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa cấu hình Cloudinary.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không đọc được ảnh.");
        }
        if (!TYPES.contains(tika.detect(bytes))) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Chỉ hỗ trợ ảnh JPEG, PNG hoặc WebP.");
        }

        String publicId = folder + UUID.randomUUID();
        Map<?, ?> result;
        try {
            result = cloudinary.uploader().upload(bytes, Map.of(
                    "resource_type", "image", "public_id", publicId, "overwrite", false,
                    "allowed_formats", "jpg,jpeg,png,webp"));
        } catch (IOException | RuntimeException e) {
            log.warn("Cloudinary upload failed for {} ({})", publicId, e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không tải được ảnh lên Cloudinary.");
        }
        cleanupOnRollback(publicId);
        Object url = result.get("secure_url");
        if (!(url instanceof String) || !((String) url).startsWith("https://")) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cloudinary không trả về URL ảnh hợp lệ.");
        }
        return (String) url;
    }

    // Compensate for a later upload or database failure in the same transaction.
    private void cleanupOnRollback(String publicId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    try {
                        cloudinary.uploader().destroy(publicId, Map.of("resource_type", "image"));
                    } catch (IOException | RuntimeException e) {
                        log.warn("Could not clean up Cloudinary image {}", publicId);
                    }
                }
            }
        });
    }
}
