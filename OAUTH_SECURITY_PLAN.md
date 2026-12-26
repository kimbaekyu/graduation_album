# Graduation Album OAuth2 + Security Implementation Plan for Codex

## 0. 문서 목적

이 문서는 `graduation_album` 프로젝트에서 Codex를 이용해 아래 기능을 **단계적으로 구현**하기 위한 작업 지침이다.

- Spring Security 도입
- 기존 관리자 세션 로그인 → Spring Security Form Login 전환
- 일반 사용자 Google / Kakao / Naver OAuth2 로그인
- `USER` / `ADMIN` 권한 분리
- OAuth2 사용자 DB 통합
- 초대 코드 기반 앨범 접근 권한 확장
- 각 단계마다 JUnit5 테스트 작성
- 기존 졸업앨범 기능과 NAS 미디어 기능 회귀 방지

> 핵심 원칙  
> **기능 코드만 작성하고 테스트를 나중으로 미루지 않는다.**  
> 각 STEP은 반드시 관련 JUnit 테스트를 함께 작성하고, 전체 테스트가 통과해야 완료된 것으로 간주한다.

---

# 1. 현재 프로젝트 기준

기술 스택:

- Java 17
- Spring Boot 3.x
- Spring MVC
- Spring Data JPA
- Thymeleaf
- Bootstrap 5
- MariaDB
- H2(Test/개발 보조)
- Docker
- Synology NAS
- File System 기반 미디어 저장
- JUnit5

현재 주요 패키지:

```text
com.elementaryschool.graduation_album
 ├─ config
 ├─ domain
 ├─ repository
 ├─ service
 └─ web
     ├─ admin
     └─ media
```

현재 인증 구조:

```text
AdminAuthController
AdminLoginInterceptor
AdminGuard
HttpSession
```

목표 인증 구조:

```text
Spring Security
 ├─ ADMIN
 │   └─ Form Login
 │
 └─ USER
     └─ OAuth2 Login
         ├─ Google
         ├─ Kakao
         └─ Naver
```

---

# 2. Codex 공통 작업 규칙

Codex는 모든 STEP에서 아래 규칙을 지켜야 한다.

## 2-1. 작업 전

1. 현재 코드를 먼저 분석한다.
2. 변경 대상 파일을 먼저 나열한다.
3. 기존 기능에 미치는 영향을 설명한다.
4. 가능한 한 기존 URL과 UI 동작을 유지한다.
5. 필요 이상으로 파일을 대규모 리팩터링하지 않는다.

---

## 2-2. 구현 시

- Controller는 HTTP 요청/응답 처리에 집중한다.
- 비즈니스 로직은 Service로 이동한다.
- Repository를 Controller에서 직접 호출하는 구조를 최소화한다.
- Entity를 Form 입력 객체로 직접 사용하는 구조는 가능한 한 피한다.
- 비밀번호는 평문 저장 금지.
- 모든 비밀 값은 환경변수 사용.
- OAuth Client Secret은 Git에 포함하지 않는다.
- `application.yaml`에 실제 운영 비밀번호를 직접 작성하지 않는다.
- 하드코딩된 관리자 계정 제거.
- `provider + providerId` 조합으로 OAuth 사용자를 식별한다.
- 이메일만으로 사용자를 식별하지 않는다.

---

# 3. JUnit 공통 규칙 ⭐

모든 STEP에서 관련 테스트를 함께 작성한다.

## 반드시 적용

```text
기능 구현
   ↓
단위 테스트 작성
   ↓
통합 테스트 작성 필요 여부 판단
   ↓
./gradlew test
   ↓
전체 테스트 성공
   ↓
STEP 완료
```

## 테스트 파일 위치

```text
src/test/java/com/elementaryschool/graduation_album/
```

프로덕션 패키지 구조를 따라간다.

예:

```text
service/UserService.java

→

service/UserServiceTest.java
```

---

## 테스트 작성 원칙

### Service

- 정상 동작
- 잘못된 입력
- 존재하지 않는 데이터
- 중복 데이터
- 권한 관련 분기

### Controller

가능하면 `MockMvc` 사용.

검증 항목:

- HTTP Status
- Redirect URL
- View Name
- 인증 여부
- 권한 여부
- Model Attribute

### Security

반드시 다음 경우를 검증한다.

```text
비로그인 사용자
일반 USER
ADMIN
```

### Repository

Spring Data JPA 기본 CRUD 자체는 테스트하지 않는다.

다음의 경우만 테스트:

- custom query
- unique 조건
- provider + providerId 조회
- 복잡한 검색 조건

---

## 테스트 명명

예:

```java
@Test
void 신규_OAuth_사용자는_자동_회원가입된다() {
}
```

또는 영어 사용 시:

```java
@Test
void shouldCreateUserWhenOAuthUserLogsInFirstTime() {
}
```

한 프로젝트 내에서 스타일을 통일한다.

---

# 4. STEP 0 — 노출된 인증 정보 제거

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: High
```

## 목표

현재 코드에 포함된:

- 관리자 ID
- 관리자 Password
- MariaDB Username
- MariaDB Password
- OAuth Client Secret

등을 코드와 Git 관리 파일에서 제거한다.

## 구현

환경변수:

```text
DB_URL
DB_USERNAME
DB_PASSWORD

ADMIN_USERNAME
ADMIN_PASSWORD

GOOGLE_CLIENT_ID
GOOGLE_CLIENT_SECRET

KAKAO_CLIENT_ID
KAKAO_CLIENT_SECRET

NAVER_CLIENT_ID
NAVER_CLIENT_SECRET
```

`application.yaml` 예:

```yaml
spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
```

운영 비밀번호는 커밋하지 않는다.

## 추가 작업

- `.gitignore` 검토
- `.env.example` 생성 가능
- 실제 `.env`는 `.gitignore`
- 기존에 공개된 비밀번호는 교체가 필요하다는 내용을 README에 남기지 말고 실제 운영 환경에서 변경

## JUnit

환경변수 변경 자체는 단위 테스트 대상이 아니다.

대신:

```text
Spring Context가 Test Profile에서 정상 로딩되는지 확인
```

### 필수 테스트

```java
@SpringBootTest
class GraduationAlbumApplicationTests {

    @Test
    void contextLoads() {
    }
}
```

기존 테스트가 있다면 유지하고 정상 통과하도록 수정한다.

## 완료 조건

```text
[ ] 코드에 실제 비밀번호 없음
[ ] application.yaml에 실제 운영 비밀번호 없음
[ ] 테스트 환경 정상 로딩
[ ] ./gradlew test 성공
```

---

# 5. STEP 1 — Spring Security 기본 구성

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: High
```

## 의존성

`build.gradle`

```gradle
implementation 'org.springframework.boot:spring-boot-starter-security'
implementation 'org.springframework.boot:spring-boot-starter-oauth2-client'

testImplementation 'org.springframework.security:spring-security-test'
```

## 목표

Spring Security Filter Chain을 프로젝트에 도입한다.

초기 정책:

```text
/                       permitAll
/css/**                  permitAll
/images/**               permitAll
/media/**                현재 서비스 정책에 따라 permitAll 또는 authenticated
/admin/login             permitAll
/oauth2/**               permitAll
/login/**                permitAll

/admin/**                ADMIN
/album/**                USER 또는 ADMIN
```

## 생성 추천

```text
config/SecurityConfig.java
domain/Role.java
```

## JUnit

`SecurityConfigTest`

필수 검증:

```text
GET /            → 비로그인 접근 가능
GET /admin       → 비로그인 접근 불가
정적 리소스      → 접근 가능
```

MockMvc + Spring Security Test 사용.

## 완료 조건

```text
[ ] Spring Security 의존성 추가
[ ] SecurityFilterChain 생성
[ ] public/private URL 정책 적용
[ ] Security 관련 테스트 생성
[ ] ./gradlew test 성공
```

---

# 6. STEP 2 — 관리자 로그인 Spring Security 전환

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: High
```

## 목표

아래 구조를 제거 또는 비활성화한다.

```text
AdminLoginInterceptor
AdminGuard
직접 HttpSession 인증
하드코딩 계정 비교
```

Spring Security 기반 Form Login으로 전환한다.

## 권장 방식

관리자가 1명 또는 소수라면 초기 버전에서는:

```text
환경변수
   ↓
UserDetailsService
   ↓
BCryptPasswordEncoder
   ↓
ADMIN
```

또는 별도 `AdminUser` Entity 사용.

포트폴리오 완성도를 높이려면 최종적으로 DB 기반 Admin 계정을 권장한다.

## URL

```text
/admin/login
/admin/logout
```

기존 Thymeleaf 로그인 화면 최대한 재사용.

## JUnit

필수:

```text
로그인 성공
로그인 실패
ADMIN → /admin 접근 성공
USER → /admin 접근 403 또는 접근 차단
비로그인 → 로그인 페이지 redirect
로그아웃 성공
```

추천 파일:

```text
web/admin/AdminAuthenticationTest.java
```

## 완료 조건

```text
[ ] 직접 HttpSession 인증 제거
[ ] BCrypt 사용
[ ] ADMIN 권한 적용
[ ] 관리자 로그인 테스트
[ ] 접근 제어 테스트
[ ] ./gradlew test 성공
```

---

# 7. STEP 3 — OAuth User 도메인 설계

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: High
```

## 생성

```text
domain/User.java
domain/Role.java
domain/OAuthProvider.java

repository/UserRepository.java

service/UserService.java
```

## User 예시

```java
@Entity
@Table(
    name = "users",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_user_provider_provider_id",
            columnNames = {"provider", "provider_id"}
        )
    }
)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private OAuthProvider provider;

    private String providerId;

    private String email;

    private String name;

    private String profileImageUrl;

    @Enumerated(EnumType.STRING)
    private Role role;
}
```

## Repository

```java
Optional<User> findByProviderAndProviderId(
        OAuthProvider provider,
        String providerId
);
```

## JUnit

### UserServiceTest

검증:

```text
신규 OAuth 사용자 생성
기존 OAuth 사용자 조회
provider가 다르면 providerId가 같아도 다른 사용자
신규 사용자의 기본 권한은 USER
```

### Repository Test

`provider + providerId` unique constraint 검증.

## 완료 조건

```text
[ ] User Entity
[ ] Role
[ ] OAuthProvider
[ ] UserRepository
[ ] UserService
[ ] 단위 테스트
[ ] Repository 테스트
[ ] ./gradlew test 성공
```

---

# 8. STEP 4 — Google OAuth2 Login

## Codex 추천 모델

```text
GPT-5.6 Terra
Reasoning: Medium
```

## 목표

Google 계정으로 로그인 가능하게 한다.

## 환경변수

```text
GOOGLE_CLIENT_ID
GOOGLE_CLIENT_SECRET
```

## 로그인 URL

```text
/oauth2/authorization/google
```

## 구현

Google OAuth2 사용자 데이터에서 최소:

```text
sub
name
email
picture
```

를 추출한다.

## 주의

사용자 식별자는:

```text
provider = GOOGLE
providerId = sub
```

을 사용.

## JUnit

실제 Google 서버를 호출하지 않는다.

Mock 객체 또는 CustomOAuth2UserService 단위 테스트로 검증.

필수:

```text
Google 신규 로그인 → User 생성
Google 재로그인 → 기존 User 반환
email이 null이어도 providerId가 있으면 처리 가능 여부 정책 검증
role은 USER
```

## 완료 조건

```text
[ ] Google 로그인 설정
[ ] 신규 사용자 자동 저장
[ ] 기존 사용자 재사용
[ ] 테스트 작성
[ ] ./gradlew test 성공
```

---

# 9. STEP 5 — OAuth2 응답 추상화

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: High
```

## 목표

Google/Kakao/Naver 응답 차이를 Adapter 형태로 추상화한다.

## 추천 구조

```text
security/oauth/
 ├─ OAuth2UserInfo.java
 ├─ GoogleOAuth2UserInfo.java
 ├─ KakaoOAuth2UserInfo.java
 ├─ NaverOAuth2UserInfo.java
 ├─ OAuth2UserInfoFactory.java
 └─ CustomOAuth2UserService.java
```

## 인터페이스

```java
public interface OAuth2UserInfo {

    String getProviderId();

    String getEmail();

    String getName();

    String getProfileImageUrl();
}
```

## Factory

```text
registrationId
   ↓
google → GoogleOAuth2UserInfo
kakao  → KakaoOAuth2UserInfo
naver  → NaverOAuth2UserInfo
```

## JUnit

각 Adapter 별 테스트 작성.

```text
Google attributes parsing
Kakao nested attributes parsing
Naver response nested attributes parsing
지원하지 않는 provider 예외
```

## 완료 조건

```text
[ ] OAuth2UserInfo abstraction
[ ] Provider별 Adapter
[ ] Factory
[ ] CustomOAuth2UserService
[ ] Adapter 단위 테스트
[ ] Service 단위 테스트
[ ] ./gradlew test 성공
```

---

# 10. STEP 6 — Kakao OAuth2 Login

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: Medium~High
```

## 환경변수

```text
KAKAO_CLIENT_ID
KAKAO_CLIENT_SECRET
```

## 로그인 URL

```text
/oauth2/authorization/kakao
```

## 추출 정보

대략:

```text
id
kakao_account.email
kakao_account.profile.nickname
kakao_account.profile.profile_image_url
```

실제 응답 스펙은 현재 Kakao 공식 문서에 맞춰 구현.

## User 매핑

```text
provider = KAKAO
providerId = id
```

## JUnit

실제 Kakao 서버 호출 금지.

Mock attributes:

```text
id
kakao_account
profile
```

검증:

```text
신규 Kakao 사용자 생성
기존 Kakao 사용자 반환
중첩 JSON 파싱
email 미동의 상황
잘못된 attributes 예외
```

## 완료 조건

```text
[ ] Kakao registration/provider 설정
[ ] User DB 통합
[ ] Kakao Adapter 테스트
[ ] CustomOAuth2UserService 테스트
[ ] ./gradlew test 성공
```

---

# 11. STEP 7 — Naver OAuth2 Login

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: Medium~High
```

## 환경변수

```text
NAVER_CLIENT_ID
NAVER_CLIENT_SECRET
```

## 로그인 URL

```text
/oauth2/authorization/naver
```

## Naver 응답 형태

```text
response
 ├ id
 ├ email
 ├ name
 └ profile_image
```

## User 매핑

```text
provider = NAVER
providerId = response.id
```

## JUnit

Mock attributes 사용.

필수:

```text
Naver 신규 사용자 생성
기존 사용자 반환
response 내부 데이터 파싱
필수 providerId 누락 시 예외
```

## 완료 조건

```text
[ ] Naver 설정
[ ] Naver OAuth login
[ ] User DB 통합
[ ] 단위 테스트
[ ] ./gradlew test 성공
```

---

# 12. STEP 8 — OAuth 로그인 성공/실패 처리

## Codex 추천 모델

```text
GPT-5.6 Terra
Reasoning: Medium
```

## 목표

로그인 성공 시:

```text
/
또는
/album
```

으로 이동.

실패 시:

```text
/login?error
```

또는 사용자 친화적인 페이지 표시.

## 구현 후보

```text
OAuth2AuthenticationSuccessHandler
OAuth2AuthenticationFailureHandler
```

필요할 때만 도입.

## JUnit

검증:

```text
OAuth 성공 → 지정 경로 redirect
OAuth 실패 → 로그인 화면 redirect
인증 완료 후 SecurityContext에 USER 권한 존재
```

## 완료 조건

```text
[ ] 성공 처리
[ ] 실패 처리
[ ] redirect 테스트
[ ] 권한 테스트
[ ] ./gradlew test 성공
```

---

# 13. STEP 9 — 로그인 UI

## Codex 추천 모델

```text
GPT-5.6 Luna
Reasoning: Low~Medium
```

## 화면

```text
[ Google로 로그인 ]

[ 카카오로 로그인 ]

[ 네이버로 로그인 ]
```

링크:

```html
<a href="/oauth2/authorization/google">Google로 로그인</a>
<a href="/oauth2/authorization/kakao">카카오로 로그인</a>
<a href="/oauth2/authorization/naver">네이버로 로그인</a>
```

## JUnit

Controller/View 테스트.

검증:

```text
로그인 페이지 200
OAuth Provider 링크 존재 여부
```

HTML 세부 디자인까지 테스트하지 않는다.

## 완료 조건

```text
[ ] 로그인 UI
[ ] 3개 Provider 링크
[ ] View 테스트
[ ] ./gradlew test 성공
```

---

# 14. STEP 10 — USER / ADMIN 접근 권한 완성

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: Medium
```

## 정책

예:

```text
/               permitAll

/login/**        permitAll
/oauth2/**       permitAll

/admin/**        ADMIN

/album/**        USER or ADMIN
/classrooms/**   USER or ADMIN
/students/**     USER or ADMIN
```

미디어 정책은 서비스 요구사항에 맞춰 결정한다.

가능하면 졸업앨범 개인정보 보호를 위해 인증 사용자에게만 허용하는 것을 고려한다.

## JUnit

표 형태로 테스트:

| URL | Anonymous | USER | ADMIN |
|---|---:|---:|---:|
| `/` | O | O | O |
| `/admin` | X | X | O |
| `/album` | X | O | O |
| `/media/...` | 정책에 맞게 | 정책에 맞게 | 정책에 맞게 |

MockMvc + `@WithMockUser`

## 완료 조건

```text
[ ] 권한 정책 정의
[ ] SecurityConfig 반영
[ ] Anonymous 테스트
[ ] USER 테스트
[ ] ADMIN 테스트
[ ] ./gradlew test 성공
```

---

# 15. STEP 11 — 초대 코드 도입

## Codex 추천 모델

```text
GPT-5.6 Terra
Reasoning: Medium
```

## 목표

OAuth 로그인만 했다고 모든 앨범을 열람하게 하지 않는다.

```text
OAuth 인증
   ↓
로그인 성공
   ↓
초대 코드 확인
   ↓
앨범 접근 권한 부여
```

## 도메인 후보

```text
Invitation
 ├ id
 ├ code
 ├ classroom
 ├ expiresAt
 ├ active
 ├ maxUses
 └ usedCount
```

또는:

```text
AlbumAccess
 ├ id
 ├ user
 ├ classroom
 └ grantedAt
```

권장:

```text
Invitation
+
AlbumAccess
```

## JUnit

필수:

```text
유효한 초대 코드 → 접근권한 생성
잘못된 코드 → 실패
만료 코드 → 실패
비활성 코드 → 실패
maxUses 초과 → 실패
동일 사용자의 중복 등록 방지
```

## 완료 조건

```text
[ ] Invitation Entity
[ ] AlbumAccess Entity
[ ] Service
[ ] Repository
[ ] Controller
[ ] 단위 테스트
[ ] 통합 테스트
[ ] ./gradlew test 성공
```

---

# 16. STEP 12 — QR 초대 링크

## Codex 추천 모델

```text
GPT-5.6 Luna
Reasoning: Low~Medium
```

## 목표

초대 URL:

```text
/invite/{code}
```

QR은 이 URL을 가리킨다.

## JUnit

QR 이미지 라이브러리 내부 동작을 테스트하지 않는다.

테스트 대상:

```text
초대 URL 생성
잘못된 코드 처리
유효한 코드 처리
```

## 완료 조건

```text
[ ] QR 생성 또는 QR 링크 출력
[ ] Invite URL
[ ] Controller 테스트
[ ] ./gradlew test 성공
```

---

# 17. STEP 13 — OAuth / Security 통합 테스트

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: High
```

## 목표

개별 단위 테스트 외에 인증 전체 흐름의 회귀 테스트를 만든다.

실제 Google/Kakao/Naver 서버 호출은 하지 않는다.

## 반드시 확인

```text
Anonymous
  ↓
보호 페이지 접근
  ↓
로그인 필요

OAuth USER
  ↓
USER 권한
  ↓
앨범 접근

OAuth USER
  ↓
ADMIN 접근
  ↓
차단

ADMIN
  ↓
관리자 페이지 접근
```

## 파일 예

```text
security/SecurityIntegrationTest.java
security/OAuth2UserServiceIntegrationTest.java
```

## 완료 조건

```text
[ ] Security 통합 테스트
[ ] OAuth 사용자 통합 테스트
[ ] 권한 회귀 테스트
[ ] ./gradlew test 성공
```

---

# 18. STEP 14 — MediaController 회귀 테스트

## Codex 추천 모델

```text
GPT-5.6 Sol
Reasoning: High
```

OAuth/Security 적용 과정에서 기존 미디어 기능이 깨지지 않아야 한다.

## 테스트

```text
학생 사진
교사 사진
반 사진
학생 손편지
교사 영상
학생 영상
```

검증:

```text
파일 존재 → 200
DB에 경로 없음 → 404
실제 파일 없음 → 404
인증 정책 적용 여부
```

Range Streaming을 구현했다면 추가:

```text
Range 없음 → 200
Range 있음 → 206
잘못된 Range → 416
Accept-Ranges
Content-Range
Content-Length
```

## 완료 조건

```text
[ ] 기존 이미지 테스트
[ ] 기존 영상 테스트
[ ] Security 적용 후 회귀 없음
[ ] Range 테스트
[ ] ./gradlew test 성공
```

---

# 19. STEP 15 — CI에서 모든 테스트 실행

## Codex 추천 모델

```text
GPT-5.6 Terra
Reasoning: Medium
```

GitHub Actions:

```text
push
pull_request
   ↓
Java 17
   ↓
./gradlew test
   ↓
./gradlew build
```

## 원칙

테스트 실패 시 Build 실패.

## 완료 조건

```text
[ ] GitHub Actions 생성
[ ] test 자동 실행
[ ] build 자동 실행
[ ] 실패 시 pipeline 실패
```

---

# 20. 전체 목표 아키텍처

```text
                       Browser
                          │
                    Spring Security
                          │
          ┌───────────────┴───────────────┐
          │                               │
       ADMIN                            USER
          │                               │
     Form Login                      OAuth2 Login
     + BCrypt                  ┌─────────┼─────────┐
                              │         │         │
                           Google     Kakao      Naver
                              │         │         │
                              └─────────┼─────────┘
                                        │
                              CustomOAuth2UserService
                                        │
                                    UserService
                                        │
                                   UserRepository
                                        │
                                     MariaDB
                                        │
                                   Invitation
                                        │
                                   AlbumAccess
                                        │
                          Graduation Album Contents
                                        │
                              MediaController
                                        │
                                NAS File System
```

---

# 21. Codex 모델 사용 기준

## GPT-5.6 Luna

사용:

```text
Thymeleaf
Bootstrap
버튼
링크
간단한 Controller
단순 CRUD
QR
반복 작업
```

---

## GPT-5.6 Terra

사용:

```text
일반적인 기능 구현
DTO
Validation
Repository
JUnit 단위 테스트
GitHub Actions
Google OAuth 설정
```

---

## GPT-5.6 Sol

사용:

```text
Spring Security
OAuth2 구조 설계
CustomOAuth2UserService
Kakao/Naver OAuth
권한
통합 테스트
MediaController
Range Streaming
복잡한 리팩터링
```

---

## GPT-6 Astra

기본 구현에 사용하지 않는다.

다음의 경우에만 사용:

```text
Sol로 여러 번 수정했지만 해결되지 않는 문제

OAuth redirect loop

복잡한 Security Filter 문제

Google/Kakao/Naver 중 특정 Provider만 인증 실패하는 문제

DB + 파일 시스템 rollback 문제

Chrome/Safari 영상 Range Streaming 호환 문제

프로젝트 전체 구조 문제 분석
```

---

# 22. Codex에게 매 STEP마다 사용할 공통 프롬프트

아래 내용을 각 STEP 작업 요청 뒤에 붙인다.

```text
현재 graduation_album 프로젝트의 기존 코드를 먼저 분석한 뒤 작업해줘.

중요 규칙:

1. 기존 동작을 최대한 유지한다.
2. 변경 전에 수정 대상 파일과 작업 계획을 요약한다.
3. Controller에 비즈니스 로직을 과도하게 넣지 않는다.
4. 민감정보를 코드에 하드코딩하지 않는다.
5. 필요 없는 대규모 리팩터링은 하지 않는다.
6. 현재 STEP에서 추가/수정한 기능에 대한 JUnit5 테스트를 반드시 함께 작성한다.
7. Service 테스트는 단위 테스트 위주로 작성한다.
8. Security/Controller는 MockMvc와 spring-security-test 사용을 고려한다.
9. OAuth 테스트에서 Google/Kakao/Naver 실제 서버를 호출하지 않는다.
10. 테스트는 정상 케이스뿐 아니라 실패/예외/권한 케이스도 포함한다.
11. 기존 테스트도 모두 깨지지 않아야 한다.
12. 마지막에 ./gradlew test를 실행한다.
13. 실패하는 테스트가 있으면 원인을 수정하고 다시 실행한다.
14. 전체 테스트가 통과하기 전에는 작업 완료로 간주하지 않는다.

작업 완료 후 아래 형식으로 보고해줘.

- 변경 파일
- 구현 내용
- 추가한 테스트
- 테스트한 주요 시나리오
- ./gradlew test 결과
- 다음 STEP으로 넘어가기 전에 주의할 점
```

---

# 23. 한 번에 한 STEP만 구현

Codex에게 다음처럼 요청한다.

```text
OAUTH_SECURITY_PLAN.md를 기준으로 STEP 1만 구현해줘.

다음 STEP은 구현하지 마.
현재 STEP의 JUnit 테스트까지 작성하고
./gradlew test가 모두 통과한 뒤 결과를 알려줘.
```

그 다음:

```text
OAUTH_SECURITY_PLAN.md를 기준으로 STEP 2를 구현해줘.

STEP 1의 기존 테스트를 유지하고
STEP 2에 필요한 JUnit 테스트를 추가해줘.
전체 ./gradlew test가 성공해야 한다.
```

이 방식으로 진행한다.

---

# 24. STEP 완료 체크리스트

Codex는 매 STEP 완료 전 스스로 확인한다.

```text
[ ] 요구 기능 구현 완료
[ ] 기존 기능 회귀 없음
[ ] JUnit 테스트 추가
[ ] 정상 케이스 테스트
[ ] 실패 케이스 테스트
[ ] 권한이 관련된 경우 권한 테스트
[ ] 실제 외부 OAuth 서버를 테스트에서 호출하지 않음
[ ] 비밀번호/Secret 하드코딩 없음
[ ] ./gradlew test 성공
```

---

# 25. 최종 완료 조건

다음이 모두 완료되어야 OAuth/Security 작업이 끝난 것으로 간주한다.

```text
[ ] Spring Security 적용
[ ] 관리자 Form Login + BCrypt
[ ] Google OAuth 로그인
[ ] Kakao OAuth 로그인
[ ] Naver OAuth 로그인
[ ] User DB 통합
[ ] provider + providerId 식별
[ ] USER / ADMIN 권한 분리
[ ] 초대 코드 기반 AlbumAccess
[ ] OAuth 단위 테스트
[ ] Security 통합 테스트
[ ] Media 회귀 테스트
[ ] 모든 JUnit 테스트 성공
[ ] GitHub Actions에서 test/build 성공
[ ] 운영 Secret 환경변수화
```

---

# 26. 가장 중요한 원칙

```text
기능 구현 완료 ≠ STEP 완료

기능 구현
+
JUnit 테스트
+
기존 테스트 통과
+
전체 ./gradlew test 성공

= STEP 완료
```
