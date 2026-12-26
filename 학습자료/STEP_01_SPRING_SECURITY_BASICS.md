# STEP 1 — Spring Security 기본 구성

## 1. 이번 STEP의 목표

Spring MVC Controller에 요청이 도착하기 전에 인증·인가 정책을 적용하는 Spring Security 필터 체인을 프로젝트에 도입합니다.

이번 단계에서 적용한 정책은 다음과 같습니다.

| 요청 | 비로그인 접근 |
|---|---|
| `/` | 허용 |
| `/css/**`, `/images/**` | 허용 |
| `/media/**` | 현재는 허용 |
| `/classes/**`, `/students/**` | OAuth 도입 전까지 허용 |
| `/admin/login`, `/admin/logout` | 허용 |
| `/admin/**` | 관리자만 허용 |

앨범과 미디어를 로그인 사용자에게만 공개하는 최종 정책은 OAuth 로그인이 준비된 뒤 STEP 10에서 적용합니다.

## 2. 변경한 파일

| 파일 | 역할 |
|---|---|
| `build.gradle` | Spring Security, OAuth2 Client, Security Test 의존성 추가 |
| `config/SecurityConfig.java` | URL 접근 정책과 Security Filter Chain 정의 |
| `domain/Role.java` | `USER`, `ADMIN` 역할 정의 |
| `config/SecurityConfigTest.java` | 공개·관리자·정적 리소스 접근 테스트 |
| `GraduationAlbumApplicationTests.java` | 보안 설정이 포함된 애플리케이션 컨텍스트 테스트 |

## 3. 요청 처리 흐름

```text
브라우저 요청
    │
    ▼
Servlet Container
    │
    ▼
Spring Security Filter Chain
    ├─ 공개 URL인가? ──────────────── 허용
    ├─ ADMIN 권한이 있는가? ───────── 허용
    ├─ 기존 관리자 세션이 있는가? ─── 임시 허용
    └─ 허용 조건이 없는가? ────────── 로그인 페이지로 이동 또는 거부
    │
    ▼
DispatcherServlet
    │
    ▼
Interceptor
    │
    ▼
Controller
```

중요한 점은 Security Filter가 MVC의 Controller와 Interceptor보다 먼저 실행된다는 것입니다. 필터에서 차단된 요청은 Controller까지 도달하지 않습니다.

## 4. 의존성 이해하기

```gradle
implementation 'org.springframework.boot:spring-boot-starter-security'
implementation 'org.springframework.boot:spring-boot-starter-oauth2-client'
testImplementation 'org.springframework.security:spring-security-test'
```

- `starter-security`: 인증, 인가, Security Filter Chain을 제공합니다.
- `starter-oauth2-client`: 이후 Google·Kakao·Naver OAuth2 로그인을 구현할 기반입니다.
- `spring-security-test`: MockMvc에서 로그인 사용자와 CSRF 등을 테스트할 수 있게 합니다.

Security 의존성만 추가하고 설정을 작성하지 않으면 Spring Boot의 기본 보안이 적용되어 대부분의 요청이 로그인 대상으로 바뀝니다. 그래서 프로젝트 요구에 맞는 `SecurityFilterChain`을 직접 정의해야 합니다.

## 5. SecurityFilterChain 읽기

```java
@Bean
SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(authorize -> authorize
            .requestMatchers("/", "/css/**", "/images/**").permitAll()
            .requestMatchers("/admin/**").access(legacySessionOrAdminRole())
            .anyRequest().permitAll()
    );

    return http.build();
}
```

규칙은 위에서 아래로 평가됩니다. 따라서 구체적인 공개 경로인 `/admin/login`을 `/admin/**`보다 먼저 선언해야 합니다.

### permitAll

인증 정보가 없어도 접근을 허용합니다. 메인 페이지, 로그인 페이지, CSS처럼 로그인 전에도 필요한 리소스에 사용합니다.

### access

단순한 `hasRole`보다 복잡한 판단을 수행할 때 사용합니다. 현재는 다음 두 조건 중 하나를 만족하면 관리자 요청을 허용합니다.

```text
ROLE_ADMIN 보유
또는
기존 HttpSession의 ADMIN_LOGGED_IN 값이 true
```

기존 세션 조건은 STEP 2 전까지 관리자 기능을 유지하기 위한 임시 호환 코드입니다. STEP 2에서 Spring Security Form Login으로 전환하면 삭제합니다.

### anyRequest

앞선 규칙과 일치하지 않은 모든 요청에 적용됩니다. 현재 기존 앨범 기능의 회귀를 막기 위해 허용하고 있으며, STEP 10에서 인증 기반 정책으로 강화합니다.

## 6. 인증과 인가의 차이

### 인증(Authentication)

사용자가 누구인지 확인하는 과정입니다.

예:

- 아이디와 비밀번호 로그인
- Google OAuth 로그인
- 세션에 저장된 로그인 정보 복원

### 인가(Authorization)

인증된 사용자가 특정 기능을 사용할 권한이 있는지 확인하는 과정입니다.

예:

- USER는 졸업앨범 열람 가능
- ADMIN은 관리자 페이지 접근 가능
- USER는 관리자 페이지 접근 불가

면접에서는 보통 **인증 후 인가가 수행된다**고 설명하면 됩니다.

## 7. Role과 Authority

프로젝트의 역할은 다음 enum으로 표현합니다.

```java
public enum Role {
    USER,
    ADMIN
}
```

Spring Security에서 `hasRole("ADMIN")`은 내부적으로 `ROLE_ADMIN` 권한을 찾습니다. 반면 `hasAuthority("ADMIN")`은 정확히 `ADMIN` 문자열을 찾습니다.

```text
hasRole("ADMIN")       → ROLE_ADMIN 확인
hasAuthority("ADMIN") → ADMIN 확인
```

역할 문자열 규칙이 섞이지 않도록 프로젝트 전체에서 한 방식을 일관되게 사용해야 합니다.

## 8. CSRF

Spring Security를 적용하면 CSRF 보호가 기본으로 활성화됩니다. GET 조회 요청에는 토큰이 필요하지 않지만 POST·PUT·DELETE처럼 상태를 변경하는 요청에는 CSRF 토큰이 필요합니다.

Thymeleaf의 `th:action`을 사용하는 POST form에는 Spring Security가 CSRF 값을 연결할 수 있습니다. 테스트에서 POST 요청을 만들 때는 다음처럼 토큰을 추가합니다.

```java
mockMvc.perform(post("/admin/login")
        .with(csrf()));
```

편의를 위해 CSRF를 전체 비활성화하는 것은 일반적인 웹 애플리케이션에서 권장하지 않습니다.

## 9. 테스트 코드가 검증하는 것

`SecurityConfigTest`는 다음 시나리오를 검증합니다.

### 공개 메인 페이지

```java
mockMvc.perform(get("/"))
        .andExpect(status().isOk());
```

### 비로그인 관리자 접근

```java
mockMvc.perform(get("/admin"))
        .andExpect(status().is3xxRedirection());
```

### 공개 정적 리소스

```java
mockMvc.perform(get("/css/site.css"))
        .andExpect(status().isOk());
```

### 기존 관리자 세션 호환성

```java
mockMvc.perform(get("/admin")
        .sessionAttr(AdminAuthController.SESSION_KEY, true))
        .andExpect(status().isOk());
```

이 테스트는 보안 기능 추가로 기존 관리자 화면이 갑자기 차단되는 회귀를 방지합니다.

## 10. 면접 대비 질문

### Q1. Spring Security Filter와 MVC Interceptor의 차이는 무엇인가요?

Filter는 Servlet 계층에서 DispatcherServlet보다 먼저 실행됩니다. Interceptor는 DispatcherServlet이 Handler를 찾은 뒤 Controller 실행 전후에 동작합니다. 인증·인가처럼 모든 웹 요청에 공통으로 적용되는 기능은 보통 Security Filter에서 처리합니다.

### Q2. 인증과 인가의 차이는 무엇인가요?

인증은 사용자의 신원을 확인하는 과정이고, 인가는 확인된 사용자가 특정 자원에 접근할 권한이 있는지 판단하는 과정입니다.

### Q3. `permitAll()`과 필터 제외는 같은가요?

아닙니다. `permitAll()` 요청도 Security Filter Chain을 통과하지만 접근 판단에서 허용됩니다. 필터 제외는 Security 자체를 통과하지 않으므로 보안 헤더 같은 기능도 적용되지 않을 수 있습니다.

### Q4. Security 규칙의 순서가 중요한 이유는 무엇인가요?

요청과 처음 일치한 규칙이 적용되기 때문입니다. `/admin/**`를 먼저 선언하면 `/admin/login`도 관리자 권한을 요구해 로그인 페이지에 접근하지 못할 수 있습니다.

### Q5. CSRF는 어떤 공격을 방어하나요?

로그인된 사용자의 브라우저가 공격자의 페이지를 통해 사용자의 의도와 무관한 상태 변경 요청을 보내는 공격을 방어합니다.

### Q6. 왜 현재 임시 세션 호환 계층이 필요한가요?

Security Filter는 기존 MVC Interceptor보다 먼저 요청을 차단합니다. STEP 2 이전에도 기존 관리자 로그인을 유지하려면 기존 세션 상태를 Security 인가 판단에 임시로 연결해야 합니다.

## 11. 직접 해볼 실습

1. `/admin/login`을 공개 목록에서 잠시 제거하고 발생하는 리다이렉트 문제를 확인합니다.
2. `SecurityConfigTest`의 정적 리소스 경로를 존재하지 않는 파일로 바꿔 404와 403의 차이를 확인합니다.
3. `Role.ADMIN`과 `ROLE_ADMIN` 문자열 관계를 본인의 말로 설명합니다.
4. MockMvc 테스트에 CSRF 없는 POST 요청을 추가해 403 응답을 확인합니다.
5. 브라우저 개발자 도구에서 `/admin` 응답의 `Location` 헤더를 확인합니다.

## 12. STEP 2와의 연결

STEP 2에서는 다음 레거시 구조를 제거합니다.

- `AdminLoginInterceptor`
- `AdminGuard`
- Controller의 직접 `HttpSession` 인증
- `SecurityConfig`의 기존 세션 호환 인가 코드

그 대신 환경변수 기반 관리자 계정을 `UserDetailsService`에 등록하고, BCrypt와 Spring Security Form Login을 적용합니다.

## 13. 완료 체크리스트

- [x] Spring Security 의존성 추가
- [x] OAuth2 Client 기반 의존성 추가
- [x] Security Test 의존성 추가
- [x] `SecurityFilterChain` 등록
- [x] 공개 URL 정책 적용
- [x] 관리자 URL 보호
- [x] `USER`, `ADMIN` 역할 정의
- [x] 기존 관리자 세션 호환성 유지
- [x] MockMvc 보안 테스트 작성
- [x] 전체 테스트 성공 (`BUILD SUCCESSFUL`)
