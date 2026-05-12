package com.example.multimodalai.dto;

import java.time.Instant;

import com.example.multimodalai.media.UploadedMedia;

public record ReceiptAnalysisResponse(
        String task,
        String fileName,
        String contentType,
        ReceiptExtraction receipt,
        Instant analyzedAt
) {

    public static ReceiptAnalysisResponse of(String task, UploadedMedia media, ReceiptExtraction receipt) {
        return new ReceiptAnalysisResponse(
                task,
                media.originalFilename(),
                media.contentType(),
                receipt,
                Instant.now()
        );
    }
}
