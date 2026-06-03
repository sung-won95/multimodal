package com.example.multimodalai.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.multimodalai.dto.AnalysisResponse;
import com.example.multimodalai.dto.ExpenseDecision;
import com.example.multimodalai.dto.ExpenseReviewResponse;
import com.example.multimodalai.dto.ReceiptAnalysisResponse;
import com.example.multimodalai.dto.ReceiptExtraction;
import com.example.multimodalai.dto.ReceiptItem;
import com.example.multimodalai.media.UploadedMedia;
import com.example.multimodalai.media.UploadedMediaFactory;

@Service
@Profile("mock")
public class MockMultimodalAnalysisService implements MultimodalAnalysisService {

    private final UploadedMediaFactory uploadedMediaFactory;

    public MockMultimodalAnalysisService(UploadedMediaFactory uploadedMediaFactory) {
        this.uploadedMediaFactory = uploadedMediaFactory;
    }

    @Override
    public AnalysisResponse analyzeImage(MultipartFile image, String question) {
        UploadedMedia media = uploadedMediaFactory.from(image);
        return AnalysisResponse.of("analyze-image", media, """
                mock 응답입니다.
                실제 모델 호출 대신 파일 메타데이터만 확인했습니다.
                질문: %s
                파일: %s (%s)
                """.formatted(question, media.originalFilename(), media.contentType()));
    }

    @Override
    public AnalysisResponse reviewUi(MultipartFile image, String context) {
        UploadedMedia media = uploadedMediaFactory.from(image);
        return AnalysisResponse.of("review-ui", media, """
                | 화면 위치 | 문제 | 왜 문제인지 | 개선 제안 |
                |---|---|---|---|
                | mock | 실제 이미지 분석 없음 | mock 프로필입니다 | OPENAI_API_KEY 설정 후 기본 프로필로 실행하세요 |

                화면 맥락: %s
                """.formatted(context));
    }

    @Override
    public ReceiptAnalysisResponse extractReceipt(MultipartFile image) {
        UploadedMedia media = uploadedMediaFactory.from(image);
        ReceiptExtraction receipt = new ReceiptExtraction(
                "Mock Store",
                "2026-05-12",
                List.of(new ReceiptItem(
                        "강의용 샘플 품목",
                        1,
                        new BigDecimal("10000"),
                        new BigDecimal("10000"),
                        1.0
                )),
                new BigDecimal("10000"),
                new BigDecimal("1000"),
                new BigDecimal("11000"),
                List.of("mock 프로필에서는 실제 OCR/이미지 분석을 수행하지 않습니다.")
        );
        return ReceiptAnalysisResponse.of("extract-receipt", media, receipt);
    }

    @Override
    public ExpenseReviewResponse checkExpense(MultipartFile image, String purpose) {
        UploadedMedia media = uploadedMediaFactory.from(image);
        ReceiptExtraction receipt = new ReceiptExtraction(
                "Mock Store",
                "2026-06-04",
                List.of(new ReceiptItem(
                        "팀 회의 점심 식대",
                        1,
                        new BigDecimal("11000"),
                        new BigDecimal("11000"),
                        1.0
                )),
                new BigDecimal("10000"),
                new BigDecimal("1000"),
                new BigDecimal("11000"),
                List.of("mock 프로필에서는 실제 이미지 분석을 수행하지 않습니다.")
        );
        ExpenseDecision decision = new ExpenseDecision(
                "APPROVED",
                "식비",
                new BigDecimal("11000"),
                "mock 응답입니다. 식비 한도 30000원 이하로 승인 가능한 예시입니다.",
                "업무 관련 식사는 1인 30000원까지 허용됩니다.",
                List.of("실제 수업에서는 OpenAI 프로필로 Tool Calling 동작을 확인하세요.")
        );
        return ExpenseReviewResponse.of("check-expense", media, receipt, decision);
    }
}
