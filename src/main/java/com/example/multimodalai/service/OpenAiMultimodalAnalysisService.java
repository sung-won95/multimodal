package com.example.multimodalai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.multimodalai.dto.AnalysisResponse;
import com.example.multimodalai.dto.ExpenseDecision;
import com.example.multimodalai.dto.ExpenseReviewResponse;
import com.example.multimodalai.dto.ReceiptAnalysisResponse;
import com.example.multimodalai.dto.ReceiptExtraction;
import com.example.multimodalai.media.UploadedMedia;
import com.example.multimodalai.media.UploadedMediaFactory;
import com.example.multimodalai.tool.ExpensePolicyTools;

@Service
@Profile("!mock")
public class OpenAiMultimodalAnalysisService implements MultimodalAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(OpenAiMultimodalAnalysisService.class);

    private final ChatClient chatClient;
    private final UploadedMediaFactory uploadedMediaFactory;
    private final ExpensePolicyTools expensePolicyTools;

    public OpenAiMultimodalAnalysisService(
            ChatClient.Builder chatClientBuilder,
            UploadedMediaFactory uploadedMediaFactory,
            ExpensePolicyTools expensePolicyTools
    ) {
        this.chatClient = chatClientBuilder.build();
        this.uploadedMediaFactory = uploadedMediaFactory;
        this.expensePolicyTools = expensePolicyTools;
    }

    @Override
    public AnalysisResponse analyzeImage(MultipartFile image, String question) {
        UploadedMedia media = uploadedMediaFactory.from(image);
        String prompt = blankToDefault(question, """
                첨부한 이미지를 한국어로 설명해줘.
                보이는 것과 추정한 것을 구분하고, 확실하지 않은 내용은 확실하지 않다고 말해줘.
                """);
        String result = callWithImage("analyze-image", media, prompt, defaultSystemPrompt());
        return AnalysisResponse.of("analyze-image", media, result);
    }

    @Override
    public AnalysisResponse reviewUi(MultipartFile image, String context) {
        UploadedMedia media = uploadedMediaFactory.from(image);
        String prompt = """
                첨부한 이미지는 웹/앱 UI 화면 캡처입니다.

                화면 맥락:
                %s

                다음 기준으로 UX 리뷰를 해주세요.
                1. 사용자가 헷갈릴 만한 부분
                2. 클릭해야 할 버튼이나 다음 행동이 명확한지
                3. 화면의 정보 우선순위
                4. 접근성 또는 모바일 가독성 문제
                5. 개선 제안

                출력은 마크다운 표로 작성하세요.
                컬럼은 "화면 위치", "문제", "왜 문제인지", "개선 제안"입니다.
                보이지 않는 내용은 추정하지 말고 "확인 필요"라고 표시하세요.
                """.formatted(blankToDefault(context, "별도 화면 맥락이 제공되지 않았습니다."));

        String result = callWithImage("review-ui", media, prompt, defaultSystemPrompt());
        return AnalysisResponse.of("review-ui", media, result);
    }

    @Override
    public ReceiptAnalysisResponse extractReceipt(MultipartFile image) {
        UploadedMedia media = uploadedMediaFactory.from(image);
        ReceiptExtraction receipt = callWithReceipt("extract-receipt", media, receiptExtractionPrompt(), defaultSystemPrompt());
        return ReceiptAnalysisResponse.of("extract-receipt", media, receipt);
    }

    @Override
    public ExpenseReviewResponse checkExpense(MultipartFile image, String purpose) {
        UploadedMedia media = uploadedMediaFactory.from(image);
        ReceiptExtraction receipt = callWithReceipt(
                "check-expense.extract-receipt",
                media,
                receiptExtractionPrompt(),
                defaultSystemPrompt()
        );
        ExpenseDecision decision = callExpenseReviewWithTools(receipt, purpose);
        return ExpenseReviewResponse.of("check-expense", media, receipt, decision);
    }

    private String callWithImage(String operation, UploadedMedia media, String userPrompt, String systemPrompt) {
        ChatResponse response = chatClient.prompt()
                .system(systemPrompt)
                .user(user -> user
                        .text(userPrompt)
                        .media(media.mimeType(), media.resource()))
                .call()
                .chatResponse();

        logTokenUsage(operation, response);
        return contentFrom(response);
    }

    private ReceiptExtraction callWithReceipt(String operation, UploadedMedia media, String userPrompt, String systemPrompt) {
        ResponseEntity<ChatResponse, ReceiptExtraction> response = chatClient.prompt()
                .system(systemPrompt)
                .user(user -> user
                        .text(userPrompt)
                        .media(media.mimeType(), media.resource()))
                .call()
                .responseEntity(ReceiptExtraction.class);

        logTokenUsage(operation, response.getResponse());
        return response.getEntity();
    }

    private ExpenseDecision callExpenseReviewWithTools(ReceiptExtraction receipt, String purpose) {
        ResponseEntity<ChatResponse, ExpenseDecision> response = chatClient.prompt()
                .system("""
                        당신은 회사 경비 검토 담당 AI 조교입니다.

                        반드시 지켜야 할 규칙:
                        1. 회사 경비 규정은 추측하지 말고 제공된 도구로 조회하세요.
                        2. 영수증의 총액, 품목, 사용 목적을 보고 가장 적절한 카테고리를 고르세요.
                        3. 카테고리를 고른 뒤 getExpensePolicy 도구로 규정을 확인하세요.
                        4. 도구 결과에 없는 규정은 만들어내지 마세요.
                        5. 최종 status는 APPROVED, REJECTED, NEEDS_REVIEW 중 하나만 사용하세요.
                        6. 영수증 추출 결과에 needsReview가 있으면 최종 판단에도 반영하세요.
                        """)
                .user("""
                        영수증 추출 결과:
                        %s

                        사용 목적:
                        %s

                        위 정보를 바탕으로 회사 경비 처리 가능 여부를 판단하세요.
                        응답은 ExpenseDecision DTO에 매핑 가능한 JSON 객체 하나로 작성하세요.
                        """.formatted(receipt, blankToDefault(purpose, "사용 목적이 제공되지 않았습니다.")))
                .tools(expensePolicyTools)
                .call()
                .responseEntity(ExpenseDecision.class);

        logTokenUsage("check-expense.review", response.getResponse());
        return response.getEntity();
    }

    private static String receiptExtractionPrompt() {
        return """
                첨부한 영수증 또는 표 이미지를 읽고 구조화해주세요.

                출력은 아래 Java DTO에 매핑 가능한 JSON 객체 하나만 사용하세요.
                형식:
                {
                  "merchant": "상호명 또는 null",
                  "date": "날짜 또는 null",
                  "items": [
                    {
                      "name": "품목명",
                      "quantity": 1,
                      "unitPrice": 1000,
                      "lineTotal": 1000,
                      "confidence": 0.9
                    }
                  ],
                  "subtotal": 1000,
                  "tax": 100,
                  "total": 1100,
                  "needsReview": ["확실하지 않은 항목"]
                }

                금액과 수량은 숫자로 출력하세요.
                흐릿하거나 보이지 않는 값은 추측하지 말고 null 또는 needsReview에 기록하세요.
                """;
    }

    private static void logTokenUsage(String operation, ChatResponse response) {
        if (response == null || response.getMetadata() == null || response.getMetadata().getUsage() == null) {
            log.info("OpenAI token usage operation={} usage=unavailable", operation);
            return;
        }

        Usage usage = response.getMetadata().getUsage();
        log.info(
                "OpenAI token usage operation={} model={} promptTokens={} completionTokens={} totalTokens={}",
                operation,
                response.getMetadata().getModel(),
                usage.getPromptTokens(),
                usage.getCompletionTokens(),
                usage.getTotalTokens()
        );
    }

    private static String contentFrom(ChatResponse response) {
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            return "";
        }
        return response.getResult().getOutput().getText();
    }

    private static String defaultSystemPrompt() {
        return """
                당신은 멀티모달 입력을 분석하는 한국어 AI 조교입니다.
                이미지에서 실제로 확인 가능한 내용과 추정을 구분하세요.
                개인정보, 얼굴, 신분증, 민감한 속성은 필요 이상으로 식별하거나 단정하지 마세요.
                """;
    }

    private static String blankToDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value;
    }
}
