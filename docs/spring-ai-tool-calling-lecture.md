# Spring AI Tool Calling 실습 강의자료

## 멀티모달 영수증에서 회사 경비 검토까지

이 자료는 `multimodal-spring-ai-boot4` 프로젝트의 Tool Calling 실습 브랜치를 기준으로 합니다.

강의 목표는 단순히 `@Tool` 문법을 외우는 것이 아닙니다. 수강생이 아래 구조를 이해하도록 돕는 것입니다.

```text
AI 모델이 모든 일을 직접 하는 것이 아니라,
모델은 필요한 도구를 요청하고,
Spring Boot 애플리케이션이 안전하게 도구를 실행한다.
```

오늘의 한 문장:

> Tool Calling은 모델에게 권한을 넘기는 기능이 아니라, 모델의 판단과 애플리케이션의 실행 경계를 나누는 구조입니다.

---

## 수업 정보

| 항목 | 내용 |
|---|---|
| 예상 시간 | 90~120분 |
| 대상 | Spring Boot 경험은 있지만 AI 앱 개발 경험이 적은 수강생 |
| 선행 내용 | Spring AI 이론, `ChatClient`, 멀티모달 입력, Structured Output |
| 실습 프로젝트 | `multimodal-spring-ai-boot4` |
| 핵심 API | `POST /api/multimodal/check-expense` |
| 기준 버전 | Spring Boot 4.0.5, Spring AI 2.0.0-M5 |

---

## 수업 전 준비

강사는 아래를 확인합니다.

```bash
git switch feature/tool-calling-expense-review
./gradlew --gradle-user-home .gradle-cache test
```

API 키 없이 수업 흐름만 확인하려면 mock 모드로 실행합니다.

```bash
SPRING_PROFILES_ACTIVE=mock ./gradlew --gradle-user-home .gradle-cache bootRun
```

실제 OpenAI Tool Calling까지 보여주려면 환경변수를 설정합니다.

```bash
export OPENAI_API_KEY="your-api-key"
export OPENAI_CHAT_MODEL="gpt-4o"
./gradlew --gradle-user-home .gradle-cache bootRun
```

주의:

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY:}
```

API 키는 `application.yml`에 직접 넣지 않습니다.

---

## 오늘의 결과물

수업이 끝나면 프로젝트에 아래 기능이 들어갑니다.

```http
POST /api/multimodal/check-expense
```

요청:

- 영수증 이미지
- 사용 목적

응답:

- 영수증 추출 결과
- 회사 경비 검토 결과
- 승인/반려/검토필요 상태
- 판단 근거
- 사람이 확인해야 할 항목

예시 응답:

```json
{
  "task": "check-expense",
  "fileName": "receipt-sample.png",
  "contentType": "image/png",
  "receipt": {
    "merchant": "Mock Store",
    "date": "2026-06-04",
    "total": 11000,
    "needsReview": []
  },
  "decision": {
    "status": "APPROVED",
    "category": "식비",
    "approvedAmount": 11000,
    "reason": "식비 한도 30000원 이하입니다.",
    "policySummary": "업무 관련 식사는 1인 30000원까지 허용됩니다.",
    "needsReview": []
  }
}
```

---

# 1. 도입: 왜 Tool Calling인가

## 질문으로 시작하기

수강생에게 먼저 질문합니다.

```text
"이 영수증을 회사 경비로 처리할 수 있을까요?"
```

이 질문은 단순 이미지 분석 문제가 아닙니다.

모델이 영수증 이미지를 읽을 수 있어도, 아래 정보는 기본적으로 모릅니다.

- 회사의 식비 한도
- 교통비 인정 범위
- 사무용품 구매 기준
- 출장 숙박비 승인 조건
- 필요한 증빙 자료

모델에게 모든 규정을 프롬프트에 넣을 수도 있습니다. 하지만 실무에서는 규정이 자주 바뀌고, 데이터가 많아지고, 권한도 생깁니다.

그래서 모델이 필요한 정보를 애플리케이션 도구로 요청하게 합니다.

---

## Tool Calling의 핵심

모델이 직접 Java 코드를 실행하는 것은 아닙니다.

모델은 이런 요청을 합니다.

```json
{
  "toolName": "getExpensePolicy",
  "arguments": {
    "category": "식비"
  }
}
```

Spring AI와 애플리케이션은 이 요청을 받아 실제 Java 메서드를 실행합니다.

```java
expensePolicyTools.getExpensePolicy("식비");
```

그 결과를 다시 모델에게 전달하면, 모델은 도구 결과를 근거로 최종 답변을 만듭니다.

```mermaid
sequenceDiagram
    participant User as 사용자
    participant API as Spring API
    participant ChatClient as ChatClient
    participant Model as AI Model
    participant Tool as ExpensePolicyTools

    User->>API: 영수증 이미지 + 사용 목적
    API->>ChatClient: ReceiptExtraction + tools(...)
    ChatClient->>Model: 사용자 요청 + 사용 가능한 도구 목록
    Model-->>ChatClient: getExpensePolicy("식비") 요청
    ChatClient->>Tool: Java 메서드 실행
    Tool-->>ChatClient: 식비 규정 반환
    ChatClient->>Model: 도구 결과 전달
    Model-->>ChatClient: 최종 경비 판단
    ChatClient-->>API: ExpenseDecision
```

강의 포인트:

- 모델은 요청합니다.
- 애플리케이션은 실행합니다.
- 백엔드 개발자는 어떤 도구를 열지 결정합니다.
- 도구는 권한이므로 필요한 요청에만 연결합니다.

---

# 2. 이전 멀티모달 실습 복습

기존 프로젝트에는 이미 영수증 추출 API가 있습니다.

```http
POST /api/multimodal/extract-receipt
```

핵심 코드는 [OpenAiMultimodalAnalysisService.java](../src/main/java/com/example/multimodalai/service/OpenAiMultimodalAnalysisService.java)에 있습니다.

```java
ResponseEntity<ChatResponse, ReceiptExtraction> response = chatClient.prompt()
        .system(systemPrompt)
        .user(user -> user
                .text(userPrompt)
                .media(media.mimeType(), media.resource()))
        .call()
        .responseEntity(ReceiptExtraction.class);
```

이것은 Structured Output입니다.

모델 응답을 문자열로 받는 것이 아니라 `ReceiptExtraction` DTO로 받습니다.

오늘 추가한 `check-expense`는 그 다음 단계입니다.

```text
이미지 -> ReceiptExtraction -> Tool Calling -> ExpenseDecision
```

---

## Structured Output과 Tool Calling 비교

| 구분 | Structured Output | Tool Calling |
|---|---|---|
| 핵심 질문 | 응답을 어떤 형식으로 받을까? | 모델이 어떤 도구를 호출하게 할까? |
| 예시 | 영수증을 JSON으로 추출 | 경비 규정 조회 |
| 모델 역할 | 정보를 구조화 | 필요한 도구와 인자 선택 |
| 앱 역할 | DTO 매핑 | 도구 실행과 결과 전달 |
| 위험 | 오독, DTO 매핑 실패 | 권한, 잘못된 도구 실행 |

---

# 3. 오늘 구현 구조

추가된 주요 파일:

| 파일 | 역할 |
|---|---|
| [ExpensePolicy.java](../src/main/java/com/example/multimodalai/dto/ExpensePolicy.java) | 도구가 반환하는 회사 규정 DTO |
| [ExpenseDecision.java](../src/main/java/com/example/multimodalai/dto/ExpenseDecision.java) | 모델이 반환하는 최종 판단 DTO |
| [ExpenseReviewResponse.java](../src/main/java/com/example/multimodalai/dto/ExpenseReviewResponse.java) | API 응답 DTO |
| [ExpensePolicyTools.java](../src/main/java/com/example/multimodalai/tool/ExpensePolicyTools.java) | `@Tool` 메서드 정의 |
| [MultimodalController.java](../src/main/java/com/example/multimodalai/controller/MultimodalController.java) | `/check-expense` 엔드포인트 |
| [OpenAiMultimodalAnalysisService.java](../src/main/java/com/example/multimodalai/service/OpenAiMultimodalAnalysisService.java) | 실제 Tool Calling 호출 |
| [MockMultimodalAnalysisService.java](../src/main/java/com/example/multimodalai/service/MockMultimodalAnalysisService.java) | API 키 없는 테스트 응답 |

전체 흐름:

```mermaid
flowchart LR
    A["MultipartFile<br/>영수증 이미지"] --> B["UploadedMediaFactory"]
    B --> C["ReceiptExtraction<br/>Structured Output"]
    C --> D["Expense Review Prompt"]
    D --> E["ChatClient.tools(...)"]
    E --> F["ExpensePolicyTools<br/>@Tool"]
    F --> G["ExpenseDecision"]
    G --> H["ExpenseReviewResponse"]
```

---

# 4. 실습 1: DTO 읽기

## ExpensePolicy

[ExpensePolicy.java](../src/main/java/com/example/multimodalai/dto/ExpensePolicy.java)

```java
public record ExpensePolicy(
        String category,
        BigDecimal limitAmount,
        boolean allowed,
        String rule,
        List<String> requiredEvidence
) {
    public ExpensePolicy {
        requiredEvidence = requiredEvidence == null ? List.of() : List.copyOf(requiredEvidence);
    }
}
```

이 DTO는 모델의 최종 응답이 아닙니다.

도구가 모델에게 제공하는 조회 결과입니다.

예를 들어 `getExpensePolicy("식비")`가 호출되면 아래 같은 결과가 모델에게 전달됩니다.

```json
{
  "category": "식비",
  "limitAmount": 30000,
  "allowed": true,
  "rule": "업무 관련 식사는 1인 30000원까지 허용됩니다.",
  "requiredEvidence": ["영수증", "사용 목적", "참석자 또는 회의명"]
}
```

---

## ExpenseDecision

[ExpenseDecision.java](../src/main/java/com/example/multimodalai/dto/ExpenseDecision.java)

```java
public record ExpenseDecision(
        String status,
        String category,
        BigDecimal approvedAmount,
        String reason,
        String policySummary,
        List<String> needsReview
) {
    public ExpenseDecision {
        needsReview = needsReview == null ? List.of() : List.copyOf(needsReview);
    }
}
```

이 DTO는 모델의 최종 판단입니다.

`status`는 아래 세 값 중 하나로 받도록 프롬프트에서 제한합니다.

```text
APPROVED
REJECTED
NEEDS_REVIEW
```

강의 포인트:

- 실제 운영에서는 `enum`을 쓰는 편이 좋습니다.
- 실습에서는 모델의 JSON 매핑을 쉽게 보기 위해 `String`으로 둡니다.

---

# 5. 실습 2: Tool 만들기

핵심 파일:

[ExpensePolicyTools.java](../src/main/java/com/example/multimodalai/tool/ExpensePolicyTools.java)

```java
@Component
public class ExpensePolicyTools {

    @Tool(description = """
            회사 경비 규정에서 특정 카테고리의 한도, 허용 여부, 필요 증빙을 조회합니다.
            사용 가능한 카테고리: 식비, 교통비, 사무용품, 숙박비, 기타
            """)
    public ExpensePolicy getExpensePolicy(
            @ToolParam(description = "조회할 경비 카테고리. 예: 식비, 교통비, 사무용품, 숙박비, 기타")
            String category
    ) {
        ...
    }
}
```

중요한 것은 `@Tool` 설명입니다.

모델은 도구 설명을 보고 이 도구를 언제 써야 할지 판단합니다.

나쁜 설명:

```java
@Tool(description = "조회")
```

좋은 설명:

```java
@Tool(description = """
        회사 경비 규정에서 특정 카테고리의 한도, 허용 여부, 필요 증빙을 조회합니다.
        사용 가능한 카테고리: 식비, 교통비, 사무용품, 숙박비, 기타
        """)
```

도구 설명이 구체적일수록 모델이 올바른 도구와 인자를 선택할 가능성이 높습니다.

---

## 도구 호출 로그

`ExpensePolicyTools`에는 로그가 들어 있습니다.

```java
log.info("Expense policy tool called category={}", normalizedCategory);
```

실제 모델 모드에서 이 로그가 보이면, 모델이 도구 호출을 요청했고 Spring Boot 애플리케이션이 Java 메서드를 실행했다는 뜻입니다.

수업 중 이 로그를 보여주면 Tool Calling의 경계가 눈에 잘 들어옵니다.

---

# 6. 실습 3: ChatClient에 도구 연결하기

핵심 메서드:

[OpenAiMultimodalAnalysisService.java](../src/main/java/com/example/multimodalai/service/OpenAiMultimodalAnalysisService.java)

```java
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
```

가장 중요한 줄:

```java
.tools(expensePolicyTools)
```

이 호출에만 `ExpensePolicyTools`를 모델에게 제공합니다.

---

## 왜 defaultTools가 아니라 tools인가

모든 요청에 도구를 열어두면 편해 보입니다.

```java
chatClientBuilder.defaultTools(expensePolicyTools).build();
```

하지만 이 실습에서는 요청별로 연결합니다.

```java
chatClient.prompt()
        .tools(expensePolicyTools)
```

이유:

- 일반 이미지 분석에는 경비 규정 도구가 필요 없습니다.
- UI 리뷰에도 경비 규정 도구가 필요 없습니다.
- 도구는 권한이므로 필요한 요청에만 열어주는 편이 안전합니다.

---

# 7. 실습 4: Controller와 HTTP 요청

Controller에 새 엔드포인트가 추가되었습니다.

[MultimodalController.java](../src/main/java/com/example/multimodalai/controller/MultimodalController.java)

```java
@PostMapping(value = "/check-expense", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
ExpenseReviewResponse checkExpense(
        @RequestParam("image") MultipartFile image,
        @RequestParam(value = "purpose", required = false) String purpose
) {
    return analysisService.checkExpense(image, purpose);
}
```

HTTP 요청은 [multimodal-demo.http](../http/multimodal-demo.http)에 있습니다.

```http
### 8. Receipt expense policy check with tool calling
POST {{baseUrl}}/api/multimodal/check-expense
Content-Type: multipart/form-data; boundary=SpringAiBoundary

--SpringAiBoundary
Content-Disposition: form-data; name="purpose"

팀 회의 점심 식대로 사용했습니다. 회사 경비로 처리 가능한지 확인해주세요.
--SpringAiBoundary
Content-Disposition: form-data; name="image"; filename="receipt-sample.png"
Content-Type: image/png

< ./assets/receipt-sample.png
--SpringAiBoundary--
```

---

# 8. 테스트 절차

## 1단계: 컴파일과 테스트

```bash
./gradlew --gradle-user-home .gradle-cache test
```

기대 결과:

```text
BUILD SUCCESSFUL
```

---

## 2단계: mock 모드 테스트

```bash
SPRING_PROFILES_ACTIVE=mock ./gradlew --gradle-user-home .gradle-cache bootRun
```

요청:

```bash
curl -X POST http://localhost:8080/api/multimodal/check-expense \
  -F "image=@http/assets/receipt-sample.png" \
  -F "purpose=팀 회의 점심 식대로 사용했습니다. 회사 경비로 처리 가능한지 확인해주세요."
```

기대 결과:

- HTTP 200
- `task`가 `check-expense`
- `receipt`와 `decision`이 함께 존재
- `decision.status`가 `APPROVED`

mock 응답은 실제 AI 판단이 아닙니다.

Controller, multipart 업로드, 응답 DTO 모양을 확인하기 위한 고정 응답입니다.

---

## 3단계: 실제 모델 Tool Calling 테스트

```bash
export OPENAI_API_KEY="your-api-key"
export OPENAI_CHAT_MODEL="gpt-4o"
./gradlew --gradle-user-home .gradle-cache bootRun
```

같은 요청을 실행합니다.

```bash
curl -X POST http://localhost:8080/api/multimodal/check-expense \
  -F "image=@http/assets/receipt-sample.png" \
  -F "purpose=팀 회의 점심 식대로 사용했습니다. 회사 경비로 처리 가능한지 확인해주세요."
```

로그에서 확인할 것:

```text
Expense policy tool called category=...
OpenAI token usage operation=check-expense.extract-receipt ...
OpenAI token usage operation=check-expense.review ...
```

이 로그가 보이면 모델이 경비 규정 도구를 호출한 것입니다.

---

# 9. 강사용 진행 멘트

## 도입

지난 시간에는 이미지를 모델에 넣고, 모델이 그 이미지를 설명하거나 DTO로 구조화하게 만들었습니다.

그런데 실제 업무 질문은 이미지 하나만으로 해결되지 않습니다.

"이 영수증을 회사 경비로 처리할 수 있나요?"라는 질문에는 회사 규정이 필요합니다.

모델은 회사 규정을 기본적으로 모릅니다.

오늘은 모델이 모르는 정보를 Spring Boot 애플리케이션의 도구로 조회하게 만들어보겠습니다.

---

## 핵심 개념 설명

Tool Calling은 모델에게 백엔드를 마음대로 조작하게 하는 기능이 아닙니다.

모델은 "이 도구를 이런 인자로 호출하고 싶다"고 요청합니다.

실제 Java 메서드를 실행하는 것은 애플리케이션입니다.

그래서 백엔드 개발자는 도구의 권한, 입력, 반환값, 로그, 실패 처리를 설계해야 합니다.

---

## 코드 설명

오늘 코드는 두 단계입니다.

첫 번째 단계는 기존 멀티모달 분석입니다.

```text
영수증 이미지 -> ReceiptExtraction
```

두 번째 단계가 오늘의 핵심입니다.

```text
ReceiptExtraction + 사용 목적 + ExpensePolicyTools -> ExpenseDecision
```

여기서 모델은 규정을 직접 상상하지 않고 `getExpensePolicy` 도구를 호출합니다.

---

# 10. 자주 나오는 문제

## 도구가 호출되지 않는다

확인할 것:

- `.tools(expensePolicyTools)`를 호출했는가?
- `ExpensePolicyTools`가 `@Component`인가?
- 메서드가 `public`인가?
- `@Tool` 설명이 구체적인가?
- system prompt에 "반드시 도구로 조회"라고 적었는가?
- 사용하는 모델이 tool calling을 지원하는가?

---

## DTO 매핑이 실패한다

확인할 것:

- prompt에서 "JSON 객체 하나"라고 명확히 말했는가?
- `ExpenseDecision` 필드명과 모델 응답 필드명이 일치하는가?
- `status` 값을 `APPROVED`, `REJECTED`, `NEEDS_REVIEW`로 제한했는가?
- 모델이 마크다운 코드블록까지 함께 출력하지 않는가?

---

## 실제 모델 호출이 실패한다

확인할 것:

```bash
echo $OPENAI_API_KEY
```

API 키가 비어 있으면 환경변수를 설정합니다.

```bash
export OPENAI_API_KEY="your-api-key"
```

---

# 11. 보안 포인트

Tool Calling에서 가장 중요한 원칙:

```text
읽기 전용 도구로 시작한다.
쓰기 작업은 사람 승인과 서버 검증 뒤에 실행한다.
```

오늘의 도구는 안전한 편입니다.

```java
getExpensePolicy(String category)
```

이 도구는 회사 규정을 조회만 합니다.

아래 같은 도구는 초급 실습에 바로 쓰지 않는 것이 좋습니다.

```java
deleteUser(Long userId)
refundPayment(Long paymentId)
sendEmail(String to, String body)
runSql(String sql)
executeCommand(String command)
```

운영 환경 체크리스트:

| 체크 | 설명 |
|---|---|
| 읽기/쓰기 구분 | 도구가 데이터를 변경하는지 확인 |
| 인증/인가 | 현재 사용자가 이 도구를 쓸 수 있는지 서버에서 확인 |
| 입력 검증 | 모델이 보낸 인자를 그대로 신뢰하지 않기 |
| 실행 제한 | 금액, 횟수, 대상 범위 제한 |
| 감사 로그 | 어떤 도구가 어떤 인자로 호출됐는지 기록 |
| 사람 승인 | 삭제, 환불, 발송은 사람 승인 뒤 실행 |

---

# 12. 미니 과제

## 과제 1. 새 카테고리 추가

`ExpensePolicyTools`에 새 카테고리를 추가합니다.

예시:

- 교육비
- 도서구입비
- 소프트웨어 구독비
- 통신비

그 뒤 사용 목적을 바꿔 테스트합니다.

```text
온라인 강의 결제 영수증입니다. 팀 학습 목적으로 사용했습니다.
```

---

## 과제 2. 반려 케이스 만들기

식비 한도는 30000원입니다.

영수증 총액이 70000원이라면 모델이 어떤 결론을 내리는지 확인합니다.

확인할 것:

- 도구를 호출했는가?
- 금액 비교가 맞는가?
- `REJECTED`와 `NEEDS_REVIEW` 중 어떤 결론을 냈는가?
- 이유가 도구 결과에 근거하는가?

---

## 과제 3. 도구 없이 비교하기

일시적으로 `.tools(expensePolicyTools)`를 제거하고 같은 질문을 실행합니다.

비교할 것:

- 모델이 규정을 추측하는가?
- 답변 근거가 흐려지는가?
- Tool Calling이 있을 때와 없을 때의 차이가 무엇인가?

이 비교는 수강생이 Tool Calling의 필요성을 체감하는 데 좋습니다.

---

# 13. 마무리

오늘 만든 흐름:

```text
이미지 입력
-> 멀티모달 분석
-> Structured Output
-> Tool Calling
-> 업무 판단 API
```

오늘 가져갈 핵심:

1. Structured Output은 모델 응답을 Java DTO로 받는 기술입니다.
2. Tool Calling은 모델이 필요한 도구 호출을 요청하고 앱이 실행하는 구조입니다.
3. 도구는 `@Tool`로 만들고 `ChatClient.tools(...)`로 연결합니다.
4. 도구 설명과 system prompt가 모델의 도구 사용 품질을 크게 좌우합니다.
5. Tool Calling의 보안 경계는 "모델은 요청하고, 앱이 실행한다"입니다.

다음 주제로 자연스럽게 이어지는 질문:

```text
회사 규정이 Java switch가 아니라 수십 페이지 문서라면?
프로젝트별 예산이 DB에 있다면?
사용자 권한에 따라 조회할 수 있는 규정이 다르다면?
```

이 질문이 Vector DB, RAG, MCP로 이어집니다.

---

## 참고

- Spring AI Tool Calling Reference: https://docs.spring.io/spring-ai/reference/api/tools.html
- Spring AI ChatClient Reference: https://docs.spring.io/spring-ai/reference/api/chatclient.html
