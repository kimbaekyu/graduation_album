# STEP 7. Naver OAuth2 로그인

> 상태: 완료. 애플리케이션 구현, 자동 테스트, Naver 개발자 센터 설정 및 실제 로그인을 확인했습니다.

## 이번 단계의 목표

Google·Kakao와 같은 사용자 도메인을 유지하면서 Naver 로그인을 추가합니다. Provider마다 인증 주소와 사용자 JSON 구조는 다르지만, 로그인 이후 서비스 로직은 `OAuth2UserInfo` 인터페이스를 통해 동일하게 처리합니다.

## 요청 흐름

```text
/oauth2/authorization/naver
  → Naver 로그인·동의 화면
  → /login/oauth2/code/naver
  → access token 발급
  → https://openapi.naver.com/v1/nid/me
  → response 안의 사용자 정보 파싱
  → users 테이블에 (NAVER, providerId)로 저장 또는 갱신
```

## Naver 개발자 센터 설정

1. Naver Developers에서 애플리케이션을 등록합니다.
2. 사용 API로 **네이버 로그인**을 선택합니다.
3. 제공 정보에서 이름 또는 별명, 이메일, 프로필 사진을 선택합니다.
4. 서비스 환경은 **PC 웹**을 추가합니다.
5. 로컬 서비스 URL은 `http://localhost:8080`으로 설정합니다.
6. 로컬 Callback URL은 `http://localhost:8080/login/oauth2/code/naver`로 설정합니다.
7. NAS 배포 시에는 HTTPS 공개 주소와 `https://공개도메인/login/oauth2/code/naver`도 등록합니다.

Callback URL은 Spring Security가 만드는 주소와 글자 하나까지 같아야 합니다. Client ID와 Client Secret은 Git에 올리지 않습니다.

## 환경변수

IntelliJ 실행 구성의 Environment variables에 다음 값을 추가합니다.

```text
NAVER_CLIENT_ID=개발자센터에서 발급받은 Client ID
NAVER_CLIENT_SECRET=개발자센터에서 발급받은 Client Secret
```

로그인 시작 주소는 다음과 같습니다.

```text
http://localhost:8080/oauth2/authorization/naver
```

## 핵심 설정

`application.yaml`에는 등록 정보와 Provider endpoint를 분리합니다.

- `registration.naver`: 우리 애플리케이션의 Client ID, Secret, callback 규칙
- `provider.naver`: Naver의 인가·토큰·사용자 정보 endpoint
- `client_secret_post`: 토큰 요청 본문으로 Client 인증값 전송
- `user-name-attribute: response`: Naver 사용자 응답의 중첩 구조 표시

## 응답 Adapter

Naver 응답은 사용자 정보가 `response` 아래에 있습니다.

```json
{
  "response": {
    "id": "provider-user-id",
    "email": "user@example.com",
    "name": "홍길동",
    "nickname": "길동",
    "profile_image": "https://..."
  }
}
```

`id`는 계정 식별에 필수입니다. 이름은 `name`을 우선하고 없으면 `nickname`을 사용합니다. 이메일과 사진은 사용자가 제공에 동의하지 않을 수 있으므로 `null`을 허용합니다.

## 자동 테스트

- `NaverOAuth2LoginTest`: 로그인 시작 URL이 Naver 인가 서버로 이동하는지 확인
- `NaverOAuth2UserPersistenceTest`: 중첩 응답이 실제 H2 `users` 테이블에 `NAVER`로 저장되는지 확인
- `CustomOAuth2UserServiceTest`: 정상·선택 정보 누락·필수 ID 누락 시나리오 확인
- `OAuth2UserInfoAdapterTest`: `name`이 없을 때 `nickname` fallback 확인

## 취업 면접 대비

### OAuth2에서 Authorization Code 방식이 필요한 이유는?

브라우저가 받은 일회성 code를 서버가 access token으로 교환하므로 access token과 Client Secret을 브라우저에 직접 노출하지 않을 수 있습니다.

### 사용자 이메일을 계정의 고유 키로 쓰면 안 되는 이유는?

이메일은 제공 동의가 없을 수 있고 변경될 수도 있습니다. 이 프로젝트는 `(provider, providerId)` 조합으로 계정을 식별합니다.

### Adapter 패턴을 적용한 장점은?

Provider마다 다른 JSON 구조를 각 Adapter 안에 격리합니다. 사용자 저장 서비스는 Google의 `sub`, Kakao의 `id`, Naver의 `response.id` 차이를 알 필요가 없습니다.

## 직접 확인할 체크리스트

- [x] Naver 개발자 센터 앱 등록
- [x] 로컬 Callback URL 등록
- [x] IntelliJ 환경변수 추가
- [x] Naver 동의 화면 표시 및 실제 로그인 확인
- [x] 로그인 후 애플리케이션 복귀 확인
- [x] `users` 테이블에 Naver 사용자를 저장하는 자동 통합 테스트 확인
