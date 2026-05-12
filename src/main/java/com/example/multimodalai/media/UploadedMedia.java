package com.example.multimodalai.media;

import org.springframework.core.io.Resource;
import org.springframework.util.MimeType;

public record UploadedMedia(
        Resource resource,
        MimeType mimeType,
        String originalFilename,
        String contentType
) {
}
