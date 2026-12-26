# 졸업앨범 프로젝트 Spring 학습 노트

이 폴더는 `OAUTH_SECURITY_PLAN.md`의 진행 순서에 맞춰 구현 코드와 Spring 개념을 함께 공부하기 위한 문서 모음입니다.

## 학습 방법

각 STEP 문서는 다음 순서로 읽습니다.

1. 이번 STEP의 목적을 이해합니다.
2. 변경 파일과 요청 흐름을 따라가며 실제 코드를 읽습니다.
3. 핵심 개념을 본인의 말로 다시 설명합니다.
4. 면접 질문에 코드 없이 먼저 답해봅니다.
5. 실습 과제를 직접 수행하고 테스트를 실행합니다.

## 진행 목차

| STEP | 주제 | 권장 모델 | 상태 | 학습 문서 |
|---:|---|---|---|---|
| 0 | 민감정보 제거와 외부 설정 | GPT-5.6 Sol / High | 완료 | [STEP 0 학습 노트](STEP_00_SECRET_MANAGEMENT.md) |
| 1 | Spring Security 기본 구성 | GPT-5.6 Sol / High | 완료 | [STEP 1 학습 노트](STEP_01_SPRING_SECURITY_BASICS.md) |
| 2 | 관리자 Form Login 전환 | GPT-5.6 Sol / High | 완료 | [STEP 2 학습 노트](STEP_02_ADMIN_FORM_LOGIN.md) |
| 3 | OAuth User 도메인 설계 | GPT-5.6 Sol / High | 완료 | [STEP 3 학습 노트](STEP_03_OAUTH_USER_DOMAIN.md) |
| 4 | Google OAuth2 로그인 | GPT-5.6 Terra / Medium | 완료 | [STEP 4 학습 노트](STEP_04_GOOGLE_OAUTH2_LOGIN.md) |
| 4A | 로그인 상태 표시 | GPT-6 Sol / High | 완료 | [STEP 4A 학습 노트](STEP_04A_LOGIN_HEADER.md) |
| 4B | 사용자와 앨범 학생 연결 | GPT-6 Sol / High | 완료 | [STEP 4B 학습 노트](STEP_04B_ALUMNUS_PROFILE_MATCHING.md) |
| 4C | 관리자 프로필 승인 | GPT-6 Sol / High | 완료 | [STEP 4C 학습 노트](STEP_04C_ADMIN_PROFILE_APPROVAL.md) |
| 5 | OAuth2 응답 추상화 | GPT-5.6 Sol / High | 완료 | [STEP 5 학습 노트](STEP_05_OAUTH2_RESPONSE_ABSTRACTION.md) |
| 6 | Kakao OAuth2 로그인 | GPT-5.6 Sol / High | 완료 | [STEP 6 학습 노트](STEP_06_KAKAO_OAUTH2_LOGIN.md) |
| 7 | Naver OAuth2 로그인 | GPT-5.6 Sol / High | 완료 | [STEP 7 학습 노트](STEP_07_NAVER_OAUTH2_LOGIN.md) |
| 8 | OAuth 로그인 성공·실패 처리 | GPT-5.6 Terra / Medium | 완료 | [STEP 8 학습 노트](STEP_08_OAUTH2_LOGIN_RESULT_HANDLING.md) |
| 9 | 통합 로그인 선택 UI | GPT-5.6 Luna / Low~Medium | 완료 | [STEP 9 학습 노트](STEP_09_LOGIN_SELECTOR.md) |
| 9A | Provider 정보가 포함된 관리자 승인 요청 | GPT-5.6 Sol / High | 완료 | [STEP 9A 학습 노트](STEP_09A_OAUTH_APPROVAL_INFO.md) |
| 10 | USER·ADMIN 접근 권한 | GPT-5.6 Sol / Medium | 완료 | [STEP 10 학습 노트](STEP_10_ROLE_BASED_ACCESS_CONTROL.md) |
| 11 | 초대 코드 | GPT-5.6 Terra / Medium | 완료 | [STEP 11 학습 노트](STEP_11_INVITATION_ACCESS.md) |
| 12 | QR 초대 링크 | GPT-5.6 Luna / Low~Medium | 완료 | [STEP 12 학습 노트](STEP_12_QR_INVITATION_LINK.md) |
| 13 | OAuth·Security 통합 테스트 | GPT-5.6 Sol / High | 완료 | [STEP 13 학습 노트](STEP_13_OAUTH_SECURITY_INTEGRATION_TEST.md) |
| 14 | MediaController 회귀 테스트 | GPT-5.6 Sol / High | 완료 | [STEP 14 학습 노트](STEP_14_MEDIA_CONTROLLER_REGRESSION_TEST.md) |
| 15 | GitHub Actions CI | GPT-5.6 Terra / Medium | 예정 | 작성 예정 |
| 16 | 사용자 쪽지 기능 | GPT-5.6 Sol / High | 예정 | [STEP 16 학습 노트](STEP_16_PRIVATE_MESSAGES.md) |

## 공통 완료 기준

- 실제 민감정보가 소스와 설정 파일에 없어야 합니다.
- 정상·실패·권한 시나리오를 테스트해야 합니다.
- 기존 기능이 깨지지 않아야 합니다.
- `gradlew.bat test`가 성공해야 STEP을 완료합니다.
