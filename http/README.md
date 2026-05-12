# HTTP request demos

강의 중에는 `multimodal-demo.http`만 열어서 순서대로 실행하면 됩니다.

먼저 mock 프로필로 서버를 실행하세요.

```bash
SPRING_PROFILES_ACTIVE=mock ./gradlew --gradle-user-home .gradle-cache bootRun
```

그 다음 [multimodal-demo.http](./multimodal-demo.http)를 IntelliJ HTTP Client 또는 VS Code REST Client에서 실행합니다.

포함된 요청:

- API 정보 조회
- Actuator health 확인
- 일반 이미지 분석
- UI 스크린샷 리뷰
- 영수증 이미지 DTO 추출
- 이미지 누락 오류 케이스
- 지원하지 않는 파일 형식 오류 케이스

실제 OpenAI API로 테스트하려면 mock 프로필 없이 실행합니다.

```bash
export OPENAI_API_KEY="your-api-key"
export OPENAI_CHAT_MODEL="gpt-4o"
./gradlew --gradle-user-home .gradle-cache bootRun
```
