# STEP 16 — 사용자 쪽지 기능 계획

> 상태: 계획 단계입니다. 현재 프로젝트에는 아직 쪽지 기능을 구현하지 않았습니다.

## 목표

OAuth 로그인과 관리자 프로필 승인을 마친 사용자가 다른 승인 사용자에게 쪽지를 보내고, 받은 쪽지를 확인할 수 있도록 합니다.

## 먼저 배울 개념

- JPA 연관관계: `Message`와 발신자·수신자 `User`
- DTO와 입력 검증: `@NotBlank`, `@Size`
- 서비스 계층의 권한 검사와 객체 소유권 검사
- Spring Security의 인증 사용자와 `@PreAuthorize`
- 읽음 상태와 `readAt`를 이용한 상태 모델링
- CSRF, XSS, 스팸 방지와 개인정보 최소 노출
- Controller 테스트와 서비스 단위 테스트

## 예상 데이터 구조

```java
class Message {
    Long id;
    User senderUser;
    User receiverUser;
    String body;
    LocalDateTime createdAt;
    LocalDateTime readAt;
    MessageStatus status;
}
```

`senderUser`와 `receiverUser`는 모두 승인된 사용자여야 합니다. 학생 이름만으로 수신자를 결정하지 않고, 실제 로그인 사용자 ID를 기준으로 연결해야 동명이인에게 잘못 보내는 문제를 줄일 수 있습니다.

## 화면/API 구상

1. 받은 쪽지함: `/messages/received`
2. 보낸 쪽지함: `/messages/sent`
3. 쪽지 작성: `POST /messages`
4. 쪽지 상세 및 읽음 처리: `/messages/{id}`
5. 관리자 신고·삭제·차단 관리: `/admin/messages`

실제 URL은 구현 시 현재 프로젝트의 Controller 구조와 화면 흐름에 맞춰 확정합니다.

## 안전한 구현 체크리스트

- 승인되지 않은 계정, 로그아웃 사용자의 쪽지 전송 차단
- 받은 쪽지 상세에서 수신자 본인 여부 검사
- 본문은 HTML로 해석하지 않고 일반 텍스트로 렌더링
- 빈 문자열·과도하게 긴 본문·반복 요청 차단
- 삭제·차단된 쪽지의 사용자 노출 정책 정의
- 관리자만 모더레이션 기능에 접근
- 발신자와 수신자의 이메일·OAuth provider ID를 화면에 표시하지 않음

## 학습 순서

1. 현재 `User`와 프로필 승인 상태를 확인합니다.
2. `Message` 엔티티와 Repository를 설계합니다.
3. 쪽지 생성·조회·읽음 처리 Service를 작성합니다.
4. 소유권 및 관리자 권한 검사를 추가합니다.
5. Thymeleaf 화면과 입력 검증을 추가합니다.
6. 권한 우회, CSRF, 빈 값, 길이 제한, 읽음 처리 테스트를 작성합니다.
7. `gradlew.bat test`로 기존 OAuth·앨범 기능의 회귀 여부를 확인합니다.

## 권장 모델

`GPT-5.6 Sol / High`를 권장합니다. 쪽지는 데이터 모델보다 권한·개인정보·스팸 방지 정책을 함께 설계해야 하므로, 구현 전에 보안 경계를 먼저 검토하는 것이 중요합니다.