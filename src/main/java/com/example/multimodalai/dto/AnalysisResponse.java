package com.example.multimodalai.dto;

import java.time.Instant;

import com.example.multimodalai.media.UploadedMedia;

public record AnalysisResponse(
        String task,
        String fileName,
        String contentType,
        String result,
        Instant analyzedAt
) {

    public static AnalysisResponse of(String task, UploadedMedia media, String result) {
        return new AnalysisResponse(task, media.originalFilename(), media.contentType(), result, Instant.now());
    }
}
