# STEP 4C — 관리자 프로필 승인

**권장 모델: GPT-6 Sol (High)**

## 핵심 개념: 상태 전이

프로필 신청은 `PENDING → APPROVED` 또는 `PENDING → REJECTED`로 진행됩니다. 승인된 사용자가 다른 사진을 다시 신청하면 다시 `PENDING`이 되며, 새 승인을 받기 전에는 헤더 사진이 숨겨집니다.

`User.approveStudent()`와 `User.rejectStudent()`는 상태가 `PENDING`인지 검사합니다. 이미 처리된 신청을 다시 승인하거나 반려하는 일을 막습니다.

## 핵심 개념: 권한과 CSRF

`/admin/profile-requests/**`는 Spring Security의 `/admin/**` 규칙을 따라 `ROLE_ADMIN`만 접근할 수 있습니다. 승인·반려는 POST 폼으로 보내며 CSRF 토큰을 포함합니다.

## 핵심 개념: 서버 검증

사용자는 이름·반·사진을 골라 **신청**만 할 수 있습니다. URL이나 폼을 조작해 다른 사진을 신청해도 승인 상태로 바뀌지 않습니다. 실제 신원 확인 책임은 관리자에게 있습니다. 승인 시 동일 학생이 이미 다른 Google 계정에 승인되어 있으면 중복 승인을 거부합니다.

## 데이터베이스 확인

```sql
SELECT id, name, email, student_id, profile_approval_status
FROM users;
```

기존 `student_id` 값에 승인 상태가 비어 있으면, 새 흐름에서 자동 승인된 것으로 간주하지 않습니다.

기존 MariaDB에 같은 반·같은 이름을 막는 `uk_student_classroom_name` 인덱스가 있다면, [로컬 마이그레이션 스크립트](../scripts/apply-local-duplicate-student-migration.ps1) 또는 [NAS 적용용 SQL](../scripts/allow-duplicate-student-names.sql)을 백업 후 한 번 적용해야 합니다. JPA 엔티티에서 제약을 제거해도 이미 생성된 DB 인덱스는 `ddl-auto:update`가 자동으로 삭제하지 않습니다. 로컬 DB에는 2026-09-28에 백업 후 적용했습니다. NAS DB에는 별도 적용해야 합니다.

MariaDB가 기존 유니크 인덱스를 반 외래 키에 사용하고 있으면 `DROP INDEX`가 거부됩니다. 반 컬럼에 일반 인덱스를 만든 뒤 유니크 인덱스를 제거해야 합니다. 인덱스를 추가·삭제해도 학생 데이터 행은 삭제되지 않습니다.

관리자 학생 등록 화면의 일반 `저장`은 같은 반·같은 이름이 있으면 확인 문구를 보여 줍니다. 실제 동명이인이 맞으면 `동명이인으로 추가` 버튼을 눌러 저장합니다. 버튼만으로 DB 유니크 제약을 우회할 수는 없으므로 위 마이그레이션이 선행되어야 합니다.

## 테스트에서 볼 부분

`ProfileApprovalFlowTest`는 영문 Google 이름과 한글 앨범 이름이 달라도 신청할 수 있고, 관리자가 승인하기 전에는 헤더 사진이 노출되지 않으며, 승인 후에는 나타나는지 확인합니다. 관리자 경로에 일반 사용자가 접근할 수 없는지도 확인합니다.

## 추후 확장

Google·Kakao·Naver 로그인이 모두 연결된 뒤에는 관리자 승인 화면에 OAuth Provider 배지, OAuth 표시 이름, 제공된 이메일, OAuth 프로필 사진을 함께 표시합니다. 사용자가 폼으로 이 값을 보내는 방식이 아니라 서버가 인증 사용자와 `users` 테이블에서 직접 조회해야 조작을 막을 수 있습니다. 상세 요구사항은 [STEP 9A](STEP_09A_OAUTH_APPROVAL_INFO.md)에 정리합니다.
