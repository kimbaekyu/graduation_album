# STEP 10. USER·ADMIN 접근 권한 완성

> 상태: 완료. URL별 권한, 인증 진입점 분리와 전체 자동 테스트를 확인했습니다.

## 목표

졸업앨범의 학생 정보와 사진·영상을 비로그인 사용자에게 공개하지 않고, OAuth `USER`와 관리자 `ADMIN`에게만 제공합니다. 관리자 기능은 계속 `ADMIN`만 사용할 수 있습니다.

## 접근 정책

| URL | 비로그인 | USER | ADMIN |
|---|---:|---:|---:|
| `/` | 허용 | 허용 | 허용 |
| `/css/**`, `/images/**` | 허용 | 허용 | 허용 |
| `/oauth2/**`, `/login/**` | 허용 | 허용 | 허용 |
| `/classes/**` | 차단 | 허용 | 허용 |
| `/students/**` | 차단 | 허용 | 허용 |
| `/media/**` | 차단 | 허용 | 허용 |
| `/profile/**` | 차단 | 허용 | 허용 |
| `/admin/**` | 관리자 로그인 이동 | 403 | 허용 |

## 로그인 진입점 분리

Spring Security의 `AuthenticationEntryPoint`는 인증되지 않은 사용자가 보호된 URL을 요청했을 때 어디로 보낼지 결정합니다.

- `/admin/**`: `/admin/login`으로 이동
- 일반 앨범 보호 URL: `/?auth=required`로 이동해 통합 OAuth 로그인 안내 표시

관리자 Form Login과 일반 사용자 OAuth Login을 같은 프로젝트에서 운영하므로 진입점을 URL 영역별로 분리했습니다.

## 코드에서 확인할 개념

### `hasAnyRole("USER", "ADMIN")`

Spring Security는 내부적으로 `ROLE_USER`, `ROLE_ADMIN` 권한을 확인합니다. 졸업앨범 콘텐츠는 두 권한 중 하나가 있으면 접근할 수 있습니다.

### 인증과 인가

- 인증(Authentication): 사용자가 누구인지 확인
- 인가(Authorization): 확인된 사용자가 해당 URL을 사용할 수 있는지 결정

비로그인 사용자는 인증 진입점으로 이동하고, 로그인했지만 권한이 부족한 USER가 `/admin/**`에 접근하면 403을 받습니다.

## 테스트

- 공개 메인과 CSS는 비로그인 접근 가능
- 비로그인 사용자의 반·학생·미디어·프로필 접근 차단
- OAuth USER와 ADMIN의 앨범 미디어 접근 허용
- USER의 관리자 페이지 접근은 403
- 비로그인 관리자는 관리자 로그인 화면으로 이동
- 로그인 필요 안내 문구 렌더링

## 면접 대비

### `permitAll()`과 `authenticated()`의 차이는?

`permitAll()`은 인증 여부와 무관하게 요청을 허용합니다. `authenticated()`는 로그인 여부만 확인합니다. 이 프로젝트는 로그인 여부에 더해 역할까지 구분하기 위해 `hasAnyRole()`과 `hasRole()`을 사용합니다.

### 미디어 URL도 보호해야 하는 이유는?

HTML 페이지를 보호해도 이미지와 영상 URL이 공개되어 있으면 주소를 직접 입력해 개인정보를 조회할 수 있습니다. 따라서 페이지와 실제 미디어 endpoint를 같은 권한 정책으로 보호해야 합니다.

## 권장 모델

`GPT-5.6 Sol / Medium`
