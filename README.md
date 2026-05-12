# Multimodal Spring AI Boot 4

Spring Boot 4.0 기반 멀티모달 Spring AI 강의용 실습 프로젝트입니다.

## Stack

- Java 21
- Spring Boot 4.0.5
- Spring AI 2.0.0-M5
- OpenAI chat model starter

`build.gradle` uses `enforcedPlatform('org.springframework.boot:spring-boot-dependencies:4.0.5')` so the sample stays on Spring Boot 4.0.x even when milestone dependencies evolve.

## Package structure

```text
com.example.multimodalai
├── MultimodalSpringAiApplication
├── controller   # HTTP endpoint
├── service      # mock / OpenAI Spring AI call flow
├── dto          # API response and receipt extraction contract
├── media        # MultipartFile validation and Resource conversion
└── exception    # API error handling
```

## Run with real OpenAI model

```bash
export OPENAI_API_KEY="your-api-key"
export OPENAI_CHAT_MODEL="gpt-4o"
./gradlew bootRun
```

## Run in mock mode

API 키 없이 컨트롤러와 업로드 흐름만 확인할 수 있습니다.

```bash
SPRING_PROFILES_ACTIVE=mock ./gradlew bootRun
```

## Endpoints

```bash
curl http://localhost:8080/api/multimodal
```

강의 중에는 [http/multimodal-demo.http](./http/multimodal-demo.http)를 열어 순서대로 실행하면 됩니다. 요청 파일 안에 업로드용 샘플 이미지 경로가 포함되어 있습니다.

### Generic image analysis

```bash
curl -X POST http://localhost:8080/api/multimodal/analyze-image \
  -F "image=@sample.png" \
  -F "question=이 이미지에서 보이는 내용을 한국어로 설명해줘."
```

### UI screenshot review

```bash
curl -X POST http://localhost:8080/api/multimodal/review-ui \
  -F "image=@checkout-screen.png" \
  -F "context=쇼핑몰 결제 페이지입니다. 모바일 사용자 기준으로 리뷰해주세요."
```

### Receipt or table extraction

```bash
curl -X POST http://localhost:8080/api/multimodal/extract-receipt \
  -F "image=@receipt.jpg"
```

이 엔드포인트는 모델의 문자열 답변을 그대로 내려주지 않고, 강의에서 설명하기 좋은 Java DTO 계약으로 응답합니다.

```json
{
  "task": "extract-receipt",
  "fileName": "receipt.jpg",
  "contentType": "image/jpeg",
  "receipt": {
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
    "needsReview": ["사람이 확인해야 할 항목"]
  },
  "analyzedAt": "2026-05-12T00:00:00Z"
}
```

## Lecture points

Spring AI에서 멀티모달 입력은 `text + media`로 모델에 전달됩니다.

```java
chatClient.prompt()
    .user(user -> user
        .text("이 이미지를 분석해줘")
        .media(mimeType, resource))
    .call()
    .content();
```

이 프로젝트는 `MultipartFile -> Resource + MimeType -> ChatClient` 흐름을 보여주는 데 집중합니다.

영수증 실습은 그 다음 단계인 `ChatClient -> Java DTO -> JSON API 응답` 흐름을 보여줍니다.

```java
ReceiptExtraction receipt = chatClient.prompt()
    .system("당신은 영수증 검수 담당자입니다.")
    .user(user -> user
        .text("영수증을 DTO에 맞는 JSON으로 구조화해줘")
        .media(mimeType, resource))
    .call()
    .entity(ReceiptExtraction.class);
```

## Verify without an API key

```bash
./gradlew --gradle-user-home .gradle-cache test
SPRING_PROFILES_ACTIVE=mock ./gradlew --gradle-user-home .gradle-cache bootRun
```

## Safety notes

- 얼굴, 신분증, 차량 번호, 집 내부, 회사 화면 등 민감 정보가 포함된 이미지는 실습에 사용하지 마세요.
- 이미지 속 텍스트를 모델이 잘못 읽을 수 있으므로 숫자, 날짜, 금액은 반드시 원본과 대조하세요.
- 스크린샷 안에 보이지 않는 내용은 모델이 추정하지 않도록 프롬프트에서 제한하세요.
- 이 샘플은 강의용으로 multipart `Content-Type`을 검사합니다. 운영 환경에서는 파일 시그니처 검사, 악성 파일 검사, 저장소 격리 같은 추가 검증이 필요합니다.
