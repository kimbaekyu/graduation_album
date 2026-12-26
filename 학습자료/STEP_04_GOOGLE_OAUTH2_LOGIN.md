# STEP 4 — Google OAuth2 Login

## 1. 이번 STEP의 목표

사용자가 Google 계정으로 인증을 시작하고, Google이 제공하는 사용자 정보를 프로젝트의 OAuth 사용자 도메인에 연결합니다.

```text
/oauth2/authorization/google
        │
        ▼
Google 로그인·동의 화면
        │
        ▼
Google 사용자 정보 응답
        │
        ▼
CustomOAuth2UserService
        │
        ▼
UserService.findOrCreateOAuthUser()
```

## 2. 추가·수정한 파일

| 파일 | 역할 |
|---|---|
| `application.yaml` | Google Client ID·Secret·Scope 설정 |
| `SecurityConfig.java` | `oauth2Login`과 Custom User Service 연결 |
| `security/oauth/CustomOAuth2UserService.java` | Google 응답 파싱과 내부 User 생성·조회 |
| `application.properties` | 테스트용 Google Client 값 |
| `.env.example` | 실제 실행에 필요한 Google 환경변수 예시 |
| `CustomOAuth2UserServiceTest.java` | Google 사용자 처리 단위 테스트 |
| `GoogleOAuth2LoginTest.java` | Google 인증 시작 URL 리다이렉트 테스트 |

## 3. OAuth2 용어 정리

| 용어 | 의미 |
|---|---|
| Resource Owner | Google 계정을 가진 사용자 |
| Client | 이 졸업앨범 애플리케이션 |
| Authorization Server | Google 로그인·동의·토큰 발급 서버 |
| Resource Server | Google 사용자 정보 API |
| Client ID | Google이 애플리케이션을 식별하는 공개 식별자 |
| Client Secret | Google이 Client를 검증할 때 쓰는 비밀값 |
| Scope | 앱이 요청하는 사용자 정보 범위 |

이 프로젝트는 OAuth2 Client 역할입니다.

## 4. 환경변수 설정

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          google:
            client-id: ${GOOGLE_CLIENT_ID}
            client-secret: ${GOOGLE_CLIENT_SECRET}
            scope:
              - profile
              - email
```

실제 값은 코드나 Git에 넣지 않고 환경변수로 전달합니다.

```powershell
$env:GOOGLE_CLIENT_ID = "Google Cloud에서 발급한 Client ID"
$env:GOOGLE_CLIENT_SECRET = "Google Cloud에서 발급한 Client Secret"
```

프로젝트 최상위의 `.env.example`을 `.env`로 복사해 실제 값을 입력한 뒤, 다음 스크립트로 실행할 수 있습니다. `.env`는 `.gitignore`에 포함되어 Git에 올라가지 않습니다.

```powershell
Copy-Item ".env.example" ".env"
powershell -ExecutionPolicy Bypass -File ".\scripts\run-local.ps1"
```

`.env` 값에는 따옴표를 붙이지 않습니다. 비밀번호에 `=`가 포함돼도 사용할 수 있습니다.

Google Cloud Console에서 OAuth Client를 만들 때 로컬 개발용 Redirect URI도 등록해야 합니다.

```text
http://localhost:8080/login/oauth2/code/google
```

배포 환경에서는 실제 도메인의 HTTPS Redirect URI를 추가합니다. Redirect URI는 Google Cloud Console 등록값과 한 글자까지 정확히 일치해야 합니다.

## NAS Container Manager 배포 준비

개인 NAS에 직접 컨테이너를 외부 공개하기보다 Synology Reverse Proxy와 HTTPS 도메인 뒤에 컨테이너를 두는 구성을 권장합니다.

```text
Internet Browser
    │ HTTPS
    ▼
NAS 도메인 + Synology Reverse Proxy
    │ X-Forwarded-Proto / X-Forwarded-Host
    ▼
Spring Boot Container :8080
```

Container Manager의 환경변수에 로컬 `.env`와 같은 키를 등록합니다. NAS에서는 다음 값만 다르게 설정합니다.

```text
DB_URL=NAS에서 접근 가능한 MariaDB 주소
MEDIA_BASE_PATH=컨테이너에 마운트한 미디어 경로
FORWARD_HEADERS_STRATEGY=framework
```

Google Cloud Console에는 NAS의 실제 외부 HTTPS 주소를 다음 형식으로 추가합니다.

```text
https://앨범-도메인/login/oauth2/code/google
```

Google은 localhost를 제외한 Redirect URI에 HTTPS를 요구하며, 일반 NAS 사설 IP 주소는 사용할 수 없습니다. `http/https`, 도메인, 포트, 경로, 마지막 슬래시까지 실제 요청과 정확히 일치해야 합니다. [Google OAuth 웹 서버 문서](https://developers.google.com/identity/protocols/oauth2/web-server)

## 5. 인증 시작 URL

```text
GET /oauth2/authorization/google
```

이 URL을 호출하면 Spring Security의 `OAuth2AuthorizationRequestRedirectFilter`가 Google 동의 화면 URL을 만들고 브라우저를 리다이렉트합니다.

Google 동의 화면까지 이동하는 것은 외부 서버와의 실제 통신이지만, 현재 테스트는 리다이렉트 URL 생성만 확인하므로 Google에 로그인하거나 API를 호출하지 않습니다.

## 6. Google 응답 매핑

Google OpenID Connect 응답에서 이 STEP이 사용하는 값은 다음과 같습니다.

| Google Attribute | 프로젝트 필드 | 중요도 |
|---|---|---|
| `sub` | `providerId` | 필수 |
| `email` | `email` | 선택 |
| `name` | `name` | 선택 |
| `picture` | `profileImageUrl` | 선택 |
| 고정값 `GOOGLE` | `provider` | 필수 |

```java
User user = userService.findOrCreateOAuthUser(
        OAuthProvider.GOOGLE,
        providerId,
        email,
        name,
        profileImageUrl
);
```

### 왜 `sub`가 필수인가요?

Google이 사용자마다 제공하는 안정적인 고유 식별자이기 때문입니다. 이메일은 제공되지 않거나 변경될 수 있지만 `sub`는 사용자 식별의 기준으로 사용할 수 있습니다.

`sub`가 없으면 `OAuth2AuthenticationException`을 발생시켜 불완전한 사용자 정보로 로그인하지 못하게 합니다.

## 7. CustomOAuth2UserService

```java
@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) {
        OAuth2User oauth2User = super.loadUser(userRequest);
        return processGoogleUser(oauth2User.getAttributes());
    }
}
```

`DefaultOAuth2UserService`는 Provider의 UserInfo Endpoint를 호출해 attributes를 가져옵니다. 프로젝트의 Custom Service는 그 결과를 내부 DB 구조에 맞게 해석하고 저장합니다.

현재는 Google만 처리합니다. STEP 5에서 Google·Kakao·Naver 응답 형식을 Adapter 구조로 분리합니다.

## 8. OAuth Principal과 권한

```java
return new DefaultOAuth2User(
        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())),
        attributes,
        "sub"
);
```

Spring Security가 로그인 사용자를 나타내는 객체가 `OAuth2User`입니다. 이 객체는:

- Google attributes를 유지하고
- `sub`를 사용자 이름으로 사용하며
- DB에 저장된 Role을 `ROLE_USER` 같은 Authority로 제공합니다.

STEP 10에서 앨범 URL에 `USER` 권한을 적용할 때 이 Authority를 사용합니다.

## 9. 테스트 전략

실제 Google OAuth 서버를 테스트에서 호출하지 않습니다. 외부 네트워크, Google 계정, 동의 화면에 의존하면 테스트가 느리고 불안정해지기 때문입니다.

### CustomOAuth2UserServiceTest

- Google 신규 로그인 → `GOOGLE + sub`로 UserService 호출
- Google 재로그인 → 같은 `GOOGLE + sub`로 기존 사용자 처리
- email이 없어도 sub가 있으면 처리
- sub가 없으면 인증 예외
- OAuth principal에 `ROLE_USER` 부여

### GoogleOAuth2LoginTest

`/oauth2/authorization/google`이 Google 동의 화면 URL로 302 리다이렉트하는지 확인합니다.

## 10. 면접 대비 질문

### Q1. OAuth2와 OpenID Connect의 차이는 무엇인가요?

OAuth2는 권한 위임 프레임워크이고, OpenID Connect는 OAuth2 위에 사용자 인증과 ID Token 개념을 더한 프로토콜입니다. Google 로그인은 보통 OpenID Connect 흐름으로 사용합니다.

### Q2. Client Secret을 프론트엔드에 넣으면 안 되는 이유는 무엇인가요?

브라우저에 전달되는 JavaScript나 HTML은 사용자가 볼 수 있기 때문에 Secret이 노출됩니다. Secret은 서버 환경변수나 Secret 관리 시스템에만 보관해야 합니다.

### Q3. `sub`와 email 중 무엇을 식별자로 사용해야 하나요?

Provider가 보장하는 `sub`를 Provider 종류와 함께 식별자로 사용합니다. email은 프로필 정보로만 저장합니다.

### Q4. `DefaultOAuth2UserService`를 상속하는 이유는 무엇인가요?

기본 서비스가 OAuth Provider의 UserInfo Endpoint 호출을 처리하고, Custom Service는 받은 attributes를 프로젝트 도메인에 맞게 변환·저장하는 데 집중할 수 있기 때문입니다.

### Q5. OAuth 테스트에서 실제 Google 로그인 페이지를 열지 않는 이유는 무엇인가요?

외부 시스템과 계정 상태에 의존하면 테스트가 느리고 불안정하며 자동화하기 어렵습니다. 응답 attribute와 Service 호출을 Mock으로 검증합니다.

### Q6. Redirect URI 오류가 발생하는 대표 원인은 무엇인가요?

애플리케이션이 보낸 Redirect URI와 Google Cloud Console에 등록한 값이 scheme, domain, port, path 중 하나라도 다를 때 발생합니다.

## 11. 직접 해볼 실습

1. Google Cloud Console에서 테스트용 OAuth Client를 생성합니다.
2. 로컬 Redirect URI를 등록합니다.
3. 환경변수에 Client ID와 Secret을 설정합니다.
4. 애플리케이션을 재시작합니다.
5. 브라우저에서 `/oauth2/authorization/google`을 열어 동의 화면 이동을 확인합니다.
6. 로그인 완료 후 DB `users` 테이블에서 `provider`, `provider_id`, `role` 값을 확인합니다.

## 12. 다음 STEP과의 연결

STEP 5에서는 Provider마다 다른 응답 구조를 Adapter로 추상화합니다.

```text
Google → sub, email, name, picture
Kakao  → id, properties, kakao_account
Naver  → response.id, response.email, response.name
```

현재 Google 전용 `CustomOAuth2UserService`를 공통 `OAuth2UserInfo` 인터페이스와 Provider별 구현체로 분리합니다.

## 13. 완료 체크리스트

- [x] Google Client ID·Secret 환경변수 설정
- [x] Google OAuth2 Client 등록
- [x] `/oauth2/authorization/google` 구성
- [x] Google `sub`, `email`, `name`, `picture` 매핑
- [x] Google 신규 사용자 처리 테스트
- [x] Google 재로그인 처리 테스트
- [x] email 없는 사용자 처리 테스트
- [x] sub 없는 응답 거부 테스트
- [x] 실제 Google 서버 없는 테스트
- [x] 전체 테스트 성공 (`BUILD SUCCESSFUL`)
