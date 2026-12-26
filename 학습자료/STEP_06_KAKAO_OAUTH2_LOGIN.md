# STEP 6 — Kakao OAuth2 로그인

## 완료 결과

Kakao Developers 앱과 Spring Security Client 설정을 연결하고 실제 카카오 로그인을 확인했습니다. 자동 테스트에서는 로그인 시작 URL, 사용자 정보 변환, 데이터베이스 저장, 선택 정보 누락, 식별자 누락을 검증합니다.

## 권장 모델

`GPT-5.6 Sol / High`

OAuth Provider 설정, 중첩 JSON, 사용자 식별자와 선택 동의항목을 함께 다루므로 보안과 예외 흐름을 확인해야 합니다.

## 전체 로그인 흐름

```text
/oauth2/authorization/kakao
          ↓
https://kauth.kakao.com/oauth/authorize
          ↓
사용자 로그인 및 동의
          ↓
/login/oauth2/code/kakao
          ↓
https://kauth.kakao.com/oauth/token
          ↓
https://kapi.kakao.com/v2/user/me
          ↓
KakaoOAuth2UserInfo
          ↓
CustomOAuth2UserService
          ↓
users 테이블
```

## Spring Client 설정

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          kakao:
            provider: kakao
            client-id: ${KAKAO_REST_API_KEY}
            client-secret: ${KAKAO_CLIENT_SECRET}
            client-authentication-method: client_secret_post
            authorization-grant-type: authorization_code
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
            scope:
              - profile_nickname
              - profile_image
            client-name: Kakao

        provider:
          kakao:
            authorization-uri: https://kauth.kakao.com/oauth/authorize
            token-uri: https://kauth.kakao.com/oauth/token
            user-info-uri: https://kapi.kakao.com/v2/user/me
            user-info-authentication-method: header
            user-name-attribute: id
```

## 왜 client_secret_post인가?

카카오는 토큰 요청 본문에 Client Secret을 전달합니다. Spring Security의 `client_secret_post`는 클라이언트 인증 정보를 `application/x-www-form-urlencoded` 요청 본문에 포함하는 방식입니다.

## Redirect URI

로컬:

```text
http://localhost:8080/login/oauth2/code/kakao
```

NAS:

```text
https://실제도메인/login/oauth2/code/kakao
```

Kakao Developers에 등록된 URI와 Spring이 전송하는 URI는 프로토콜, 도메인, 포트, 경로까지 같아야 합니다.

## 사용자 정보 구조

Kakao 사용자 정보는 중첩 구조입니다.

```json
{
  "id": 123456789,
  "kakao_account": {
    "email": "user@example.com",
    "profile": {
      "nickname": "카카오 사용자",
      "profile_image_url": "https://..."
    }
  }
}
```

`KakaoOAuth2UserInfo`는 이를 다음 공통 값으로 변환합니다.

```text
providerId       ← id
email            ← kakao_account.email
name             ← kakao_account.profile.nickname
profileImageUrl  ← kakao_account.profile.profile_image_url
```

## 필수 정보와 선택 정보

### 필수

- Kakao 회원번호 `id`

### 선택

- 이메일
- 닉네임
- 프로필 사진

이메일과 프로필 사진은 사용자가 동의하지 않거나 Kakao에서 제공하지 않을 수 있습니다. 따라서 해당 값이 없어도 로그인은 성공해야 합니다. 반면 `id`가 없으면 동일 사용자를 다시 찾을 수 없으므로 인증을 중단하고 DB에 저장하지 않습니다.

## 환경변수

```dotenv
KAKAO_REST_API_KEY=실제_REST_API_키
KAKAO_CLIENT_SECRET=실제_Client_Secret
```

실제 값은 Git에 저장하지 않고 IntelliJ 실행 설정, 서버 환경변수 또는 컨테이너 환경변수로 주입합니다. `.env.example`에는 `change-me`만 기록합니다.

## OpenID Connect를 아직 사용하지 않는 이유

현재 `CustomOAuth2UserService`는 일반 OAuth2 사용자 정보 요청을 처리합니다. `openid` scope를 추가하면 Spring Security가 OIDC 전용 사용자 서비스를 선택하므로 현재 단계에서는 Kakao OpenID Connect를 활성화하지 않습니다.

## 테스트

- `KakaoOAuth2LoginTest`: 인가 URL, Client ID, scope 확인
- `CustomOAuth2UserServiceTest`: 중첩 응답 변환과 필수 ID 검증
- `OAuth2UserInfoAdapterTest`: 최신 응답 및 구형 `properties` fallback 확인
- `KakaoOAuth2UserPersistenceTest`: H2 DB에 `KAKAO` Provider로 실제 저장

## 면접 대비 질문

### OAuth2에서 redirect URI가 정확히 일치해야 하는 이유는 무엇인가요?

인가 코드를 공격자가 지정한 주소로 전달하는 것을 막기 위해 인증 서버가 사전에 등록된 URI와 요청 URI를 비교합니다.

### 이메일이 아니라 provider와 providerId를 사용자 식별자로 사용한 이유는 무엇인가요?

이메일은 동의를 받지 못하거나 변경될 수 있습니다. Provider가 발급한 회원번호와 Provider 종류를 조합해야 안정적으로 같은 계정을 찾을 수 있습니다.

### OAuth 로그인 테스트에서 외부 Kakao 서버를 직접 호출하지 않는 이유는 무엇인가요?

자동 테스트가 네트워크와 실제 계정에 의존하면 느리고 불안정해집니다. 인가 요청 생성, 응답 Adapter, 서비스 저장을 각각 분리해 검증하고 실제 로그인은 수동 통합 테스트로 확인합니다.

## 완료 기준

- [x] Kakao Developers 앱 생성
- [x] Redirect URI와 동의항목 설정
- [x] Spring Client 등록
- [x] 실제 Kakao 로그인 확인
- [x] Kakao 사용자 DB 저장 테스트
- [x] 선택 정보 누락 테스트
- [x] 필수 사용자 ID 누락 테스트
- [x] 전체 회귀 테스트
