# STEP 8. OAuth 로그인 성공·실패 처리

> 상태: 완료. 구현과 전체 자동 테스트를 확인했습니다.

## 목표

Google, Kakao, Naver 중 어느 제공자로 로그인해도 결과를 같은 방식으로 처리합니다. 성공하면 메인으로 이동해 다음 행동을 안내하고, 실패하면 토큰·에러 코드·Provider 내부 메시지를 브라우저에 노출하지 않습니다.

## 흐름

```text
OAuth 제공자 인증
  ├─ 성공 → OAuth2LoginSuccessHandler → /?oauth=success
  └─ 실패 → OAuth2LoginFailureHandler → /?oauth=failed
```

## 코드 읽기

- `OAuth2LoginSuccessHandler`: 성공 시 고정된 공개 URL로 리다이렉트합니다.
- `OAuth2LoginFailureHandler`: 예외 원문을 URL이나 화면에 싣지 않고, 재시도 가능한 일반 안내만 전달합니다.
- `home.html`: 결과 파라미터에 따라 Bootstrap 안내 문구를 표시합니다.
- `SecurityConfig`: `oauth2Login()`에 두 Handler를 연결합니다.

## 왜 실패 원문을 노출하지 않을까?

OAuth 실패 메시지에는 인증 서버의 상세 오류, Provider 설정 상태, 토큰 교환 정보가 들어갈 수 있습니다. 사용자가 이해하기 어렵고 공격자에게 단서가 될 수도 있으므로 화면에는 일반적인 문구만 보여줍니다. 상세 원인 분석은 서버 로그와 개발자 콘솔에서 수행합니다.

## 테스트

- 성공 Handler가 `/?oauth=success`로 이동하는지 확인
- 실패 Handler가 `/?oauth=failed`로 이동하는지 확인
- 실패 URL에 Provider 오류 원문이 포함되지 않는지 확인
- 메인 화면이 성공·실패 안내를 표시하는지 확인
- 기존 OAuth 사용자 테스트에서 로그인 Principal의 `ROLE_USER` 권한을 계속 확인

## 면접 대비

### AuthenticationSuccessHandler와 AuthenticationFailureHandler의 역할은?

Spring Security 인증 결과 직후의 HTTP 응답을 결정합니다. Controller보다 앞선 Security Filter Chain 안에서 실행되므로 인증 성공·실패에 맞는 리다이렉트나 응답을 일관되게 구현할 수 있습니다.

### 실패 메시지를 사용자용과 운영자용으로 분리하는 이유는?

사용자에게는 재시도 방법처럼 행동 가능한 정보만 주고, 운영자에게는 서버 로그·Provider 콘솔의 상세 오류를 제공해야 보안과 운영 편의성을 함께 확보할 수 있습니다.
