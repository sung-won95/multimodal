package com.example.multimodalai.media;

import java.io.IOException;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;

import com.example.multimodalai.exception.BadRequestException;

@Component
public class UploadedMediaFactory {

    private static final Set<String> SUPPORTED_IMAGE_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/webp"
    );

    private final long maxFileSizeBytes;

    public UploadedMediaFactory(@Value("${app.multimodal.max-file-size-bytes}") long maxFileSizeBytes) {
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public UploadedMedia from(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("분석할 이미지 파일을 업로드하세요.");
        }

        if (file.getSize() > maxFileSizeBytes) {
            throw new BadRequestException("파일 크기는 %s 이하만 허용합니다.".formatted(formatBytes(maxFileSizeBytes)));
        }

        String contentType = file.getContentType();
        if (contentType == null || !SUPPORTED_IMAGE_TYPES.contains(contentType)) {
            throw new BadRequestException("지원하는 이미지 형식은 PNG, JPEG, WEBP입니다.");
        }

        try {
            MimeType mimeType = MimeTypeUtils.parseMimeType(contentType);
            Resource resource = new NamedByteArrayResource(file.getBytes(), safeFilename(file));
            return new UploadedMedia(resource, mimeType, safeFilename(file), contentType);
        }
        catch (IOException exception) {
            throw new BadRequestException("이미지 파일을 읽을 수 없습니다.");
        }
    }

    private static String safeFilename(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            return "uploaded-image";
        }
        return originalFilename.replaceAll("[\\\\/\\r\\n\\t]", "_");
    }

    private static String formatBytes(long bytes) {
        long megabyte = 1024 * 1024;
        if (bytes >= megabyte && bytes % megabyte == 0) {
            return (bytes / megabyte) + "MB";
        }
        return bytes + "B";
    }

    private static final class NamedByteArrayResource extends ByteArrayResource {

        private final String filename;

        private NamedByteArrayResource(byte[] byteArray, String filename) {
            super(byteArray);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
