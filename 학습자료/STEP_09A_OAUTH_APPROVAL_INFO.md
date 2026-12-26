# STEP 9A — Provider 정보가 포함된 관리자 승인 요청

> 상태: 완료. 관리자 전용 DTO, OAuth 정보 표시, 신청 시각 기록 및 보안 테스트를 구현했습니다.

## 목표

사용자가 앨범 학생 사진 연결을 요청하면 관리자는 선택된 학생 정보와 함께 어떤 OAuth Provider로 인증했는지 확인할 수 있어야 합니다.

## 관리자 화면에 표시할 정보

### OAuth 인증 정보

- Provider 배지: `GOOGLE`, `KAKAO`, `NAVER`
- OAuth에서 받은 표시 이름
- OAuth에서 제공한 이메일(제공된 경우에만)
- OAuth 프로필 사진

### 앨범 연결 신청 정보

- 사용자가 입력한 한글 이름
- 선택한 반
- 선택한 학생 사진
- 신청 시각과 승인 상태

표시 예:

```text
[KAKAO] 승인 요청

OAuth 이름      김백유
OAuth 이메일    user@example.com
OAuth 프로필    [사진]

앨범 입력 이름  김백유
선택한 반       4반
앨범 사진       [사진]

[승인] [반려]
```

## 서버 신뢰 경계

Provider, OAuth 이름, 이메일, 프로필 사진을 사용자의 승인 요청 폼에 hidden input으로 넣지 않습니다. 사용자가 값을 변경할 수 있기 때문입니다.

```text
로그인 Principal
      ↓ provider + providerId
users 테이블 조회
      ↓
서버가 OAuth 정보와 학생 신청 정보를 결합
      ↓
관리자 승인 화면
```

관리자 화면은 현재 로그인 때 저장된 `User.provider`, `User.name`, `User.email`, `User.profileImageUrl`을 읽습니다.

## 노출하지 않을 정보

- OAuth Access Token
- Refresh Token
- Client Secret
- Google/Kakao/Naver REST API 키
- Provider ID 원문
- SecurityContext 또는 세션 식별자

이 값들은 관리자 승인 판단에 필요하지 않으며 유출 시 계정이나 서비스 보안에 영향을 줄 수 있습니다.

## Provider별 처리

- Google 요청: Google 배지와 Google 이름·이메일·프로필 사진
- Kakao 요청: Kakao 배지와 동의받은 닉네임·이메일·프로필 사진
- Naver 요청: Naver 배지와 동의받은 이름·이메일·프로필 사진
- Provider가 이메일이나 사진을 제공하지 않으면 `제공되지 않음`으로 표시

## 테스트

- Google 사용자의 승인 요청에 GOOGLE 정보 표시
- Kakao 사용자의 승인 요청에 KAKAO 정보 표시
- Naver 사용자의 승인 요청에 NAVER 정보 표시
- 다른 사용자의 OAuth 정보로 요청값을 조작할 수 없음
- 이메일이나 프로필 사진이 없어도 승인 화면 정상 표시
- 일반 사용자는 관리자 승인 화면에 접근할 수 없음
- Access Token과 providerId가 HTML에 노출되지 않음

## 권장 모델

`GPT-5.6 Sol / High`

## 구현에서 배울 점

`ProfileApprovalRequestView`는 Entity를 템플릿에 직접 공개하지 않는 관리자 화면 전용 DTO입니다. 화면에 필요한 Provider, OAuth 이름·이메일·사진과 학생 정보만 포함하며 `providerId`는 구조적으로 포함할 수 없습니다. 이런 방식은 실수로 민감한 필드가 화면에 노출되는 위험을 줄입니다.

`User.requestStudent()`는 요청 상태와 함께 `profileRequestedAt`을 서버 시간으로 기록합니다. 사용자가 신청 시각을 폼에서 보내지 않기 때문에 조작할 수 없습니다.

## 구현 확인

- [x] Google·Kakao·Naver Provider 배지 표시
- [x] OAuth 이름·이메일·프로필 사진 표시
- [x] 이메일·사진 미제공 시 `제공되지 않음` 또는 `사진 없음` 표시
- [x] 앨범 학생의 반·이름·사진과 신청 시각 표시
- [x] Provider ID와 토큰을 관리자 HTML에 노출하지 않음
- [x] 일반 사용자의 관리자 승인 화면 접근 차단
- [x] 전체 JUnit 테스트 통과
