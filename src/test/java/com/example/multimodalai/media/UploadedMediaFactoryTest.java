package com.example.multimodalai.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.example.multimodalai.exception.BadRequestException;

class UploadedMediaFactoryTest {

    private final UploadedMediaFactory factory = new UploadedMediaFactory(10);

    @Test
    void createsMediaForSupportedImageType() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "receipts/receipt\nsample.jpg",
                "image/jpeg",
                new byte[] {1, 2, 3}
        );

        UploadedMedia media = factory.from(file);

        assertThat(media.contentType()).isEqualTo("image/jpeg");
        assertThat(media.mimeType().toString()).isEqualTo("image/jpeg");
        assertThat(media.originalFilename()).isEqualTo("receipts_receipt_sample.jpg");
        assertThat(media.resource().getFilename()).isEqualTo("receipts_receipt_sample.jpg");
    }

    @Test
    void rejectsMissingImage() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "empty.png",
                "image/png",
                new byte[0]
        );

        assertThatThrownBy(() -> factory.from(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("분석할 이미지 파일을 업로드하세요.");
    }

    @Test
    void rejectsUnsupportedContentType() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "notes.txt",
                "text/plain",
                new byte[] {1, 2, 3}
        );

        assertThatThrownBy(() -> factory.from(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("지원하는 이미지 형식은 PNG, JPEG, WEBP입니다.");
    }

    @Test
    void rejectsOversizedImage() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "large.png",
                "image/png",
                new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11}
        );

        assertThatThrownBy(() -> factory.from(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("파일 크기는 10B 이하만 허용합니다.");
    }
}
