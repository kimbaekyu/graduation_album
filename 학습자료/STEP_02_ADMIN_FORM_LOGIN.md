# STEP 2 — 관리자 Form Login과 BCrypt

## 1. 이번 STEP의 목표

직접 구현한 세션 기반 관리자 인증을 Spring Security Form Login으로 전환합니다.

기존 구조에서는 Controller와 Interceptor가 직접 로그인 여부를 확인했습니다. 변경 후에는 Spring Security가 로그인 요청 처리, 비밀번호 검증, 인증 정보 저장, 관리자 권한 확인, 로그아웃을 담당합니다.

## 2. 제거한 레거시 구조

다음 파일과 코드가 제거됐습니다.

- `AdminLoginInterceptor`
- `WebConfig`의 관리자 인터셉터 등록
- `AdminGuard`
- Controller의 `HttpSession` 매개변수
- Controller의 `AdminGuard.requireAdmin()` 호출
- `AdminAuthController`의 아이디·비밀번호 직접 비교
- `AdminAuthController`의 직접 세션 생성과 삭제

관리자 Controller는 다시 화면과 요청 처리에 집중하고, 인증·인가는 Security Filter Chain 한 곳에서 관리합니다.

## 3. 로그인 처리 흐름

```text
관리자 로그인 폼 제출
POST /admin/login
        │
        ▼
UsernamePasswordAuthenticationFilter
        │
        ▼
UserDetailsService에서 관리자 조회
        │
        ▼
PasswordEncoder.matches(raw, encoded)
        │
   ┌────┴────┐
   │         │
 성공       실패
   │         │
   ▼         ▼
SecurityContext   /admin/login?error
   │
   ▼
HttpSession에 인증 상태 저장
   │
   ▼
/admin으로 이동
```

Controller의 `POST /admin/login` 메서드는 더 이상 존재하지 않습니다. 같은 URL을 Spring Security의 인증 필터가 처리합니다.

## 4. Form Login 설정 읽기

```java
.formLogin(form -> form
        .loginPage("/admin/login")
        .loginProcessingUrl("/admin/login")
        .defaultSuccessUrl("/admin", true)
        .failureUrl("/admin/login?error")
        .permitAll()
)
```

### loginPage

사용자에게 보여줄 로그인 화면 URL입니다. `GET /admin/login`은 Controller가 Thymeleaf 화면을 반환합니다.

### loginProcessingUrl

아이디와 비밀번호를 제출할 URL입니다. 이 POST 요청은 Controller가 아니라 Security Filter가 처리합니다.

### defaultSuccessUrl

로그인 성공 후 이동할 URL입니다. 두 번째 값이 `true`이므로 이전 요청과 관계없이 `/admin`으로 이동합니다.

### failureUrl

인증 실패 후 이동할 URL입니다. Controller는 `error` 파라미터를 확인해 오류 메시지를 모델에 담습니다.

## 5. UserDetailsService

```java
@Bean
UserDetailsService adminUserDetailsService(
        @Value("${app.admin.username}") String adminUsername,
        @Value("${app.admin.password}") String adminPassword,
        PasswordEncoder passwordEncoder) {

    UserDetails admin = User.withUsername(adminUsername)
            .password(passwordEncoder.encode(adminPassword))
            .roles(Role.ADMIN.name())
            .build();

    return new InMemoryUserDetailsManager(admin);
}
```

`UserDetailsService`는 username을 기준으로 인증에 필요한 사용자 정보를 반환하는 인터페이스입니다. 현재 관리자가 한 명이므로 환경변수의 계정을 메모리에 등록했습니다.

향후 관리자를 DB에서 관리한다면 `UserDetailsService` 구현체에서 Repository를 통해 관리자 Entity를 조회하도록 변경할 수 있습니다.

## 6. BCryptPasswordEncoder

```java
@Bean
PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

BCrypt는 비밀번호를 복호화할 수 없는 단방향 해시로 변환합니다.

주요 특징:

- 같은 비밀번호도 매번 다른 해시가 생성됩니다.
- 해시에 Salt가 포함되어 Rainbow Table 공격에 강합니다.
- 계산 비용을 조절해 무차별 대입 공격을 어렵게 합니다.
- 로그인 시 복호화하지 않고 `matches()`로 비교합니다.

```java
passwordEncoder.matches(rawPassword, encodedPassword)
```

현재 환경변수에서 받은 관리자 비밀번호는 애플리케이션 시작 시 BCrypt로 인코딩되어 메모리에 저장됩니다. 운영 환경에서는 환경변수 자체도 NAS 또는 배포 시스템의 Secret 기능으로 보호해야 합니다.

## 7. ROLE_ADMIN 인가

```java
.requestMatchers("/admin/**").hasRole(Role.ADMIN.name())
```

`hasRole("ADMIN")`은 실제로 `ROLE_ADMIN` 권한이 있는지 확인합니다.

```text
ADMIN enum
   ↓ roles("ADMIN")
ROLE_ADMIN authority
   ↓ hasRole("ADMIN")
접근 허용
```

비로그인 사용자는 로그인 화면으로 이동하고, 로그인했지만 `USER` 권한만 가진 사용자는 403 Forbidden을 받습니다.

## 8. SecurityContext와 세션

로그인 성공 후 Spring Security는 `Authentication` 객체를 `SecurityContext`에 저장합니다. 기본 웹 애플리케이션에서는 이 Context가 세션에 보관되어 다음 요청에서도 로그인 상태를 유지합니다.

직접 다음과 같은 값을 저장할 필요가 없습니다.

```java
session.setAttribute("ADMIN_LOGGED_IN", true);
```

Spring Security가 인증 객체, 권한, 세션 만료와 로그아웃을 일관된 방식으로 관리합니다.

## 9. 로그아웃 처리

```java
.logout(logout -> logout
        .logoutUrl("/admin/logout")
        .logoutSuccessUrl("/")
        .permitAll()
)
```

`POST /admin/logout` 요청이 들어오면 Spring Security가 다음 작업을 수행합니다.

- SecurityContext 제거
- 인증 상태 제거
- 세션 정리
- 메인 페이지로 리다이렉트

상태를 변경하는 POST 요청이므로 CSRF 토큰이 필요합니다.

## 10. CSRF와 Thymeleaf Form

관리자 로그인과 로그아웃 form은 `th:action`을 사용합니다. Spring Security와 Thymeleaf가 연동되면 렌더링 결과에 다음과 같은 hidden input이 추가됩니다.

```html
<input type="hidden" name="_csrf" value="...">
```

테스트에서는 실제 렌더링 결과에 `_csrf` input이 포함되는지 확인합니다. 이 검증은 화면은 정상인데 로그인 버튼을 누르면 403이 발생하는 문제를 방지합니다.

## 11. 테스트 시나리오

`AdminAuthenticationTest`는 다음을 검증합니다.

- 관리자 비밀번호가 평문이 아닌 BCrypt 해시로 저장됨
- 올바른 계정의 로그인 성공
- 잘못된 비밀번호의 로그인 실패
- 로그인 실패 메시지 표시
- 로그인 form의 CSRF 토큰
- 로그아웃 후 인증 제거와 메인 이동

`SecurityConfigTest`는 다음 권한 조합을 검증합니다.

| 사용자 | `/admin` 결과 |
|---|---|
| Anonymous | 로그인 페이지로 이동 |
| USER | 403 Forbidden |
| ADMIN | 200 OK |

MockMvc에서 가짜 인증 사용자를 만드는 방법:

```java
mockMvc.perform(get("/admin")
        .with(user("admin").roles("ADMIN")))
        .andExpect(status().isOk());
```

POST 테스트에서 CSRF 토큰을 추가하는 방법:

```java
mockMvc.perform(post("/admin/logout")
        .with(user("admin").roles("ADMIN"))
        .with(csrf()));
```

## 12. 면접 대비 질문

### Q1. BCrypt는 암호화인가요, 해시인가요?

단방향 해시입니다. 복호화하지 않으며 입력 비밀번호를 같은 알고리즘으로 검증합니다.

### Q2. 같은 비밀번호의 BCrypt 결과가 매번 다른 이유는 무엇인가요?

매번 임의의 Salt를 사용하기 때문입니다. Salt는 결과 해시에 포함되어 검증할 때 함께 사용됩니다.

### Q3. UserDetailsService의 역할은 무엇인가요?

username으로 사용자를 조회해 비밀번호와 권한을 포함한 `UserDetails`를 반환합니다. 실제 비밀번호 비교는 AuthenticationProvider와 PasswordEncoder가 수행합니다.

### Q4. Controller에 POST 로그인 메서드가 없는 이유는 무엇인가요?

`UsernamePasswordAuthenticationFilter`가 `loginProcessingUrl` 요청을 가로채 인증을 처리하기 때문입니다.

### Q5. 인증된 USER가 관리자 페이지에서 403을 받는 이유는 무엇인가요?

신원 확인은 완료됐지만 `ROLE_ADMIN` 권한이 없어서 인가 단계에서 거부되기 때문입니다.

### Q6. 로그아웃을 GET으로 구현하지 않는 이유는 무엇인가요?

로그아웃은 인증 상태를 변경하는 요청이므로 POST와 CSRF 보호를 사용하는 것이 안전합니다.

### Q7. Controller의 세션 검사보다 Security를 사용하는 장점은 무엇인가요?

접근 정책을 중앙에서 관리하고, 누락된 검사로 인한 보안 문제를 줄이며, 표준 인증·인가·세션·CSRF 기능을 사용할 수 있습니다.

## 13. 직접 해볼 실습

1. 테스트 관리자 비밀번호를 틀리게 입력해 실패 URL과 메시지를 확인합니다.
2. `roles("ADMIN")`을 `roles("USER")`로 바꾸고 관리자 접근 테스트 결과를 확인합니다.
3. 로그인 POST 테스트에서 `.with(csrf())`를 제거해 403이 발생하는지 확인합니다.
4. 로그인 성공 후 브라우저 쿠키에서 `JSESSIONID`가 생성되는지 확인합니다.
5. 로그아웃 전후 `/admin` 접근 결과를 비교합니다.

## 14. 다음 STEP과의 연결

STEP 3에서는 OAuth 사용자를 저장할 `User`, `OAuthProvider`, `UserRepository`, `UserService`를 설계합니다. 관리자 Form Login은 그대로 유지하고, 일반 사용자는 이후 OAuth2 인증을 사용하게 됩니다.

```text
ADMIN → Form Login + BCrypt
USER  → OAuth2 Login (STEP 4 이후)
```

## 15. 완료 체크리스트

- [x] 기존 관리자 Interceptor 제거
- [x] `AdminGuard` 제거
- [x] 직접 `HttpSession` 인증 제거
- [x] Form Login 적용
- [x] BCrypt 적용
- [x] `ROLE_ADMIN` 접근 정책 적용
- [x] 로그인 성공 테스트
- [x] 로그인 실패 테스트
- [x] USER 접근 차단 테스트
- [x] ADMIN 접근 성공 테스트
- [x] 로그아웃 테스트
- [x] CSRF form 렌더링 테스트
- [x] 전체 테스트 최종 실행 (`BUILD SUCCESSFUL`)
