package com.example.multimodalai.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.example.multimodalai.dto.AnalysisResponse;
import com.example.multimodalai.dto.ReceiptAnalysisResponse;
import com.example.multimodalai.dto.ReceiptItem;
import com.example.multimodalai.media.UploadedMediaFactory;

class MockMultimodalAnalysisServiceTest {

    private final MockMultimodalAnalysisService service =
            new MockMultimodalAnalysisService(new UploadedMediaFactory(10_000));

    @Test
    void extractReceiptReturnsTypedLectureContract() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "receipt.jpg",
                "image/jpeg",
                new byte[] {1, 2, 3}
        );

        ReceiptAnalysisResponse response = service.extractReceipt(file);

        assertThat(response.task()).isEqualTo("extract-receipt");
        assertThat(response.fileName()).isEqualTo("receipt.jpg");
        assertThat(response.contentType()).isEqualTo("image/jpeg");
        assertThat(response.receipt().merchant()).isEqualTo("Mock Store");
        assertThat(response.receipt().total()).isEqualByComparingTo(new BigDecimal("11000"));
        assertThat(response.receipt().items())
                .extracting(ReceiptItem::name)
                .containsExactly("강의용 샘플 품목");
        assertThat(response.receipt().needsReview())
                .contains("mock 프로필에서는 실제 OCR/이미지 분석을 수행하지 않습니다.");
    }

    @Test
    void analyzeImageKeepsUploadedFileMetadata() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "ui.png",
                "image/png",
                new byte[] {1, 2, 3}
        );

        AnalysisResponse response = service.analyzeImage(file, "무엇이 보이나요?");

        assertThat(response.task()).isEqualTo("analyze-image");
        assertThat(response.fileName()).isEqualTo("ui.png");
        assertThat(response.contentType()).isEqualTo("image/png");
        assertThat(response.result()).contains("mock 응답입니다.");
    }
}
