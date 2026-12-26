# STEP 13. OAuth·Security 통합 테스트

> 상태: 완료. Google·Kakao·Naver 사용자 저장, 역할 기반 접근 제어, 비로그인 차단과 QR 로그인 복귀를 자동 테스트로 검증했습니다.

## 이번 단계의 목표

OAuth 응답을 해석하는 작은 단위뿐 아니라 다음 구성 요소가 실제 Spring Context 안에서 함께 동작하는지 확인합니다.

```text
OAuth 공급자 응답
  → CustomOAuth2UserService
  → UserService / UserRepository
  → ROLE_USER principal
  → Spring Security Filter Chain
  → Controller / Thymeleaf 화면
```

## 추가한 통합 시나리오

### 세 OAuth 공급자 공통 처리

Google, Kakao, Naver의 서로 다른 JSON 구조를 각각 입력하여 다음 사항을 검증합니다.

- 공급자별 응답이 공통 `User` 엔티티로 저장됨
- 생성된 principal에 `ROLE_USER`가 있음
- USER는 `/profile`에 접근 가능
- USER는 `/admin`에 접근 불가(403)
- 같은 `providerId`라도 공급자가 다르면 서로 다른 사용자로 저장됨

사용자 식별 키는 이메일이 아니라 `(provider, providerId)`입니다. 이메일은 사용자가 변경하거나 제공 동의를 철회할 수 있지만 공급자 식별자는 로그인 계정을 구분하기 위한 값이기 때문입니다.

### 비로그인 접근 차단

다음 보호 경로는 인증되지 않은 요청을 컨트롤러까지 전달하지 않습니다.

- `/profile`
- `/invite`
- `/classes/**`
- `/admin/**`

앨범 경로는 통합 로그인 안내로, 관리자 경로는 관리자 로그인 화면으로 구분해 이동합니다.

### QR 로그인 후 원래 요청 복귀

STEP 12 검증 중 기존 성공 처리기가 항상 메인 페이지로 이동해 QR의 초대 코드가 사라지는 문제를 발견했습니다.

`OAuth2LoginSuccessHandler`가 `SavedRequestAwareAuthenticationSuccessHandler`를 사용하도록 수정했습니다.

```text
/invite?code=ALBUM-...
  → 로그인 필요
  → 원래 요청을 HttpSessionRequestCache에 저장
  → OAuth 로그인 성공
  → 저장된 /invite?code=... 로 복귀
  → 입력칸 자동 채움
```

저장된 요청이 없는 일반 로그인은 기존처럼 `/?oauth=success`로 이동합니다.

## 테스트 종류 구분

### 단위 테스트

클래스 하나를 빠르게 검증합니다. 예를 들어 OAuth 응답 어댑터가 `providerId`와 이름을 올바르게 추출하는지 Mockito로 확인합니다.

### 통합 테스트

`@SpringBootTest`로 실제 Spring Context, JPA Repository, Security Filter Chain을 함께 올립니다. 실행 시간은 더 길지만 객체 연결이나 보안 설정 오류를 발견하기 좋습니다.

### 외부 OAuth 실제 로그인 테스트

Google·Kakao·Naver의 실제 동의 화면과 콜백은 외부 서비스와 브라우저가 필요하므로 자동 테스트에서 실제 계정으로 로그인하지 않습니다. 자동 테스트에서는 공급자 응답 이후 애플리케이션 내부 동작을 검증하고, 실제 배포 전에는 개발자 콘솔의 Redirect URI로 수동 점검합니다.

## 주요 테스트 파일

- `OAuthSecurityIntegrationTest`: OAuth 저장부터 URL 접근 권한까지 통합 검증
- `OAuth2LoginHandlerTest`: 성공·실패 redirect와 QR 원래 요청 복귀 검증
- `SecurityConfigTest`: URL별 anonymous/USER/ADMIN 정책 검증
- `GoogleOAuth2LoginTest`, `KakaoOAuth2LoginTest`, `NaverOAuth2LoginTest`: 공급자 인증 시작 URL 검증

## 실행 명령

전체 테스트:

```powershell
.\gradlew.bat test
```

OAuth·Security 테스트만 실행:

```powershell
.\gradlew.bat test --tests "*OAuthSecurityIntegrationTest" --tests "*OAuth2LoginHandlerTest"
```

## 면접 대비

### `@SpringBootTest`와 단위 테스트를 모두 두는 이유는 무엇인가요?

단위 테스트는 실패 원인을 빠르게 찾고 경계 조건을 촘촘히 검증합니다. 통합 테스트는 실제 Bean 연결, 트랜잭션, Security Filter Chain처럼 단위 테스트가 놓치기 쉬운 구성 오류를 검증합니다. 두 테스트는 역할이 달라 함께 유지하는 것이 좋습니다.

### 인증과 인가는 어떻게 다른가요?

인증은 OAuth를 통해 사용자가 누구인지 확인하는 과정입니다. 인가는 확인된 사용자가 `/admin`이나 특정 반 앨범을 이용할 권한이 있는지 판단하는 과정입니다. 이 프로젝트에서는 `ROLE_USER`, `ROLE_ADMIN`, `AlbumAccess`가 인가에 사용됩니다.

### OAuth 테스트에서 실제 access token을 사용하지 않는 이유는 무엇인가요?

토큰은 만료되고 계정·네트워크·외부 서비스 상태에 따라 테스트가 불안정해집니다. 애플리케이션 내부 테스트에서는 공급자가 반환할 속성 구조를 입력하고 저장·권한 처리를 검증합니다. 실제 연동 여부는 별도의 수동 또는 격리된 E2E 테스트로 확인합니다.

## 권장 모델

`GPT-5.6 Sol / High`
