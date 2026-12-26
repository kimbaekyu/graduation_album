# STEP 4A — OAuth 로그인 상태를 화면에 표시하기

**권장 모델: GPT-6 Sol (High)**

로그인 성공만으로는 사용자가 자신의 로그인 상태를 알기 어렵습니다. 이번 보완에서는 모든 공개 화면의 헤더에 로그인 상태를 표시합니다.

## 동작

- 비로그인: `Google 로그인`과 `관리자` 버튼을 표시합니다.
- Google 로그인: 닉네임, 내 프로필, 로그아웃 버튼을 표시합니다.
- 관리자가 앨범 사진 연결을 승인하면 헤더는 외부 Google 이미지 대신 로컬 학생 사진을 표시합니다.
- Google 로그인 상태에서는 공개 헤더의 `관리자` 버튼을 표시하지 않습니다. Google 일반 사용자는 `ROLE_USER`이므로 관리자 기능에 접근할 수 없습니다.

## 핵심 코드

`CurrentUserViewAdvice`는 `@ControllerAdvice`와 `@ModelAttribute`를 사용합니다. 따라서 홈·반·학생 컨트롤러 각각에 로그인 사용자 정보를 넣는 코드를 중복하지 않아도 됩니다.

```java
if (!(authentication instanceof OAuth2AuthenticationToken oauthAuthentication)) {
    return null;
}
OAuth2User principal = oauthAuthentication.getPrincipal();
```

`OAuth2AuthenticationToken`은 Google 로그인으로 만들어진 Spring Security 인증 객체입니다. 그 안의 `OAuth2User`는 Google이 반환한 `name`, `email`, `picture`, `sub` 같은 사용자 속성을 가집니다.

## 화면 재사용

`templates/fragments/public-navbar.html`은 Thymeleaf fragment입니다. `home.html`, `classroom.html`, `student.html`이 동일한 헤더를 재사용하므로, 이후 헤더를 수정할 때 한 파일만 고치면 됩니다.

## 로그아웃과 CSRF

로그아웃은 상태를 바꾸는 POST 요청입니다. HTML 폼에는 CSRF 토큰을 같이 보냅니다.

```html
<input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}">
```

이는 다른 사이트가 사용자의 로그인 세션을 악용해 임의로 로그아웃시키는 CSRF 공격을 막는 Spring Security 기본 보호 장치입니다.

## 확인할 테스트

`CurrentUserNavigationTest`는 비로그인 헤더와 OAuth 로그인 헤더가 각각 올바른 버튼·닉네임을 렌더링하는지 확인합니다.
