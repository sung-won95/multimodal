package com.example.multimodalai.dto;

import java.time.Instant;

import com.example.multimodalai.media.UploadedMedia;

public record ExpenseReviewResponse(
        String task,
        String fileName,
        String contentType,
        ReceiptExtraction receipt,
        ExpenseDecision decision,
        Instant analyzedAt
) {

    public static ExpenseReviewResponse of(
            String task,
            UploadedMedia media,
            ReceiptExtraction receipt,
            ExpenseDecision decision
    ) {
        return new ExpenseReviewResponse(
                task,
                media.originalFilename(),
                media.contentType(),
                receipt,
                decision,
                Instant.now()
        );
    }
}
