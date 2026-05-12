package com.example.multimodalai.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.example.multimodalai.dto.ApiInfoResponse;
import com.example.multimodalai.dto.ReceiptAnalysisResponse;
import com.example.multimodalai.media.UploadedMediaFactory;
import com.example.multimodalai.service.MockMultimodalAnalysisService;

class MultimodalControllerTest {

    private final MultimodalController controller = new MultimodalController(
            new MockMultimodalAnalysisService(new UploadedMediaFactory(10_000))
    );

    @Test
    void infoExposesLectureEndpoints() {
        ApiInfoResponse response = controller.info();

        assertThat(response.name()).isEqualTo("Spring AI Multimodal Demo");
        assertThat(response.endpoints()).contains(
                "POST /api/multimodal/analyze-image",
                "POST /api/multimodal/review-ui",
                "POST /api/multimodal/extract-receipt"
        );
    }

    @Test
    void extractReceiptUsesTypedResponse() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "receipt.jpg",
                "image/jpeg",
                new byte[] {1, 2, 3}
        );

        ReceiptAnalysisResponse response = controller.extractReceipt(file);

        assertThat(response.receipt().merchant()).isEqualTo("Mock Store");
        assertThat(response.receipt().needsReview()).isNotEmpty();
    }
}
