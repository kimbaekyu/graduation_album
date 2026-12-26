# STEP 5 — OAuth2 응답 추상화

## 이번 단계의 목적

Google, Kakao, Naver는 같은 OAuth2 로그인이라도 사용자 정보를 서로 다른 JSON 구조로 반환합니다. 서비스 코드가 각 Provider의 키를 직접 알고 있으면 로그인 제공자를 추가할 때마다 조건문이 늘어나고, 프로필 같은 기존 기능도 함께 수정해야 합니다.

이번 단계에서는 Provider별 응답을 Adapter가 해석하고 이후 코드는 공통 인터페이스만 사용하도록 분리했습니다.

## 권장 모델

`GPT-5.6 Sol / High`

Provider별 중첩 JSON, 인증 예외, 기존 Google 세션 호환성까지 함께 판단해야 하는 단계입니다.

## 핵심 구조

```text
OAuth2 Provider 응답
        │
        ▼
OAuth2UserInfoFactory
        │
        ├─ GoogleOAuth2UserInfo
        ├─ KakaoOAuth2UserInfo
        └─ NaverOAuth2UserInfo
        │
        ▼
OAuth2UserInfo 공통 인터페이스
        │
        ▼
CustomOAuth2UserService
        │
        ├─ User 저장/조회
        └─ provider, providerId 공통 속성 생성
```

## 변경한 주요 파일

- `OAuth2UserInfo`: Provider와 무관한 사용자 정보 계약
- `GoogleOAuth2UserInfo`: Google의 평면 응답 파싱
- `KakaoOAuth2UserInfo`: `kakao_account.profile` 중첩 응답 파싱
- `NaverOAuth2UserInfo`: `response` 중첩 응답 파싱
- `OAuth2UserInfoFactory`: `registrationId`에 맞는 Adapter 생성
- `CustomOAuth2UserService`: 공통 인터페이스를 이용해 User 저장
- `OAuth2UserIdentity`: 인증 객체에서 Provider와 사용자 ID를 공통 방식으로 조회

## 공통 인터페이스

```java
public interface OAuth2UserInfo {
    String getProviderId();
    String getEmail();
    String getName();
    String getProfileImageUrl();
}
```

인터페이스를 사용하는 서비스는 Google의 `sub`, Kakao의 `id`, Naver의 `response.id`를 구분할 필요가 없습니다.

## Adapter 패턴

Adapter는 서로 다른 외부 데이터 구조를 애플리케이션이 기대하는 하나의 형태로 바꿉니다.

```text
Google: sub
Kakao : id
Naver : response.id
          ↓
getProviderId()
```

외부 API 형식의 변경 영향도 각 Adapter 내부로 제한할 수 있습니다.

## Factory 패턴

`OAuth2UserInfoFactory`는 Spring Security가 전달한 `registrationId`를 보고 적절한 Adapter를 생성합니다.

```java
OAuth2UserInfo userInfo =
        OAuth2UserInfoFactory.create(registrationId, attributes);
```

지원하지 않는 Provider는 로그인 사용자로 저장하지 않고 `OAuth2AuthenticationException`을 발생시킵니다.

## 인증 Principal 정규화

로그인 완료 후 Principal 속성에는 다음 공통 키가 포함됩니다.

```text
provider   = GOOGLE | KAKAO | NAVER
providerId = Provider에서 발급한 고유 사용자 ID
name       = 표시 이름
email      = 이메일
profileImageUrl = 프로필 이미지 URL
```

따라서 화면과 프로필 기능은 더 이상 Google의 `sub`만 직접 참조하지 않습니다. 기존 Google 테스트 세션과의 호환성을 위해 `sub` fallback도 유지했습니다.

## 중요한 보안 개념

### Provider ID가 사용자의 실제 식별자다

이메일은 사용자가 변경하거나 Provider가 제공하지 않을 수 있습니다. 사용자 식별 키는 반드시 `provider + providerId` 조합을 사용해야 합니다.

### 화면에 OAuth 내부 식별자를 노출하지 않는다

`providerId`는 내부 조회에만 사용합니다. 닉네임이나 앨범 프로필 사진처럼 필요한 정보만 화면에 표시합니다.

### 알 수 없는 Provider는 거부한다

등록되지 않은 Provider의 응답을 임의로 Google 형식으로 해석하면 계정이 잘못 연결될 수 있습니다. Factory와 Service에서 허용된 Provider만 처리합니다.

## 테스트에서 확인한 내용

- Google 평면 속성 파싱
- Kakao 중첩 속성과 숫자 ID 파싱
- Naver `response` 중첩 속성 파싱
- 지원하지 않는 Provider의 인증 실패
- 공통 `provider`, `providerId` Principal 생성
- 기존 Google `sub` 인증 객체 호환
- 기존 프로필 신청·관리자 승인 흐름 회귀 여부

## 면접 대비 질문

### 왜 if 문 대신 Adapter를 사용했나요?

Provider별 응답 해석 책임을 독립 객체에 분리해 서비스의 변경 이유를 줄이고, 새로운 Provider 추가 시 기존 로직에 미치는 영향을 제한하기 위해서입니다.

### Factory의 역할은 무엇인가요?

객체 생성 조건을 한곳에 모으고 호출자가 구체 구현 클래스를 몰라도 공통 인터페이스를 사용할 수 있게 합니다.

### 이메일을 사용자 PK처럼 사용하면 안 되는 이유는 무엇인가요?

이메일은 변경되거나 누락될 수 있고 Provider마다 동일성을 보장하지 않습니다. Provider가 보장하는 고유 ID와 Provider 종류를 조합해야 합니다.

### OAuth2User와 프로젝트 User 엔티티의 차이는 무엇인가요?

`OAuth2User`는 현재 인증 세션의 Principal이고, 프로젝트의 `User`는 프로필 승인 상태와 역할 등을 영속화하는 도메인 엔티티입니다.

## 직접 해볼 실습

1. Kakao 응답에서 `profile`이 없을 때 `properties.nickname` fallback 테스트를 작성합니다.
2. Naver 응답에서 `name`이 없고 `nickname`만 있을 때의 테스트를 작성합니다.
3. 빈 Provider ID가 들어오면 저장 메서드가 호출되지 않는지 Mockito로 검증합니다.

## 완료 상태

- [x] 공통 인터페이스
- [x] Google/Kakao/Naver Adapter
- [x] Factory
- [x] CustomOAuth2UserService 연결
- [x] 공통 Principal 식별자
- [x] Adapter·Service·기존 화면 흐름 테스트
