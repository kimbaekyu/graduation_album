# STEP 4B — OAuth 사용자와 졸업앨범 학생 연결

**권장 모델: GPT-6 Sol (High)**

Google 로그인 계정은 졸업앨범의 학생 레코드와 자동으로 같은 사람이 되지 않습니다. OAuth 사용자(`users`)가 신청한 학생(`student`)은 `student_id`에, 승인 상태는 `profile_approval_status`에 저장합니다.

## 이름과 본인 확인

Google 로그인 시 서버가 저장한 `users.name`은 읽기 전용으로 보여 줍니다. Google 이름은 영문일 수 있으므로, 앨범의 한글 이름은 별도로 입력해 검색합니다. 한글 이름 입력 자체는 신원 확인이 아닙니다.

> Google 기본 OAuth `profile` 범위는 별도의 한글 실명 속성을 제공하지 않습니다. `name`은 사용자가 Google 계정에 등록한 표기 그대로이며, 영문 이름일 수 있습니다. 한글 이름을 안전하게 쓰려면 별도 본인 확인 또는 관리자 승인 절차가 필요합니다.

학생을 고르는 POST 요청에서 서버는 학생 ID, 입력한 이름, 반이 서로 맞는지 확인합니다. 신청만으로 프로필이 공개되지 않도록 승인 상태도 확인합니다.

```java
if (selectedStudent != null && storedUser.getProfileApprovalStatus() == ProfileApprovalStatus.APPROVED) {
    return new CurrentOAuthUser(selectedStudent.getName(), photoUrl, true);
}
```

기존 `student_id`만 있고 승인 상태가 비어 있는 계정은 승인된 것으로 간주하지 않습니다.

## 선택 흐름

1. Google 로그인 이름을 읽기 전용으로 확인합니다.
2. 앨범의 한글 이름과 반을 입력해 사진을 찾습니다.
3. 동명이인 사진이 여러 개면 본인의 사진 하나를 골라 신청합니다.
4. 신청은 `PENDING` 상태로 저장됩니다. 관리자는 Google 계정과 신청한 사진을 확인합니다.
5. 관리자 승인(`APPROVED`) 후에만 헤더에 로컬 앨범 사진과 한글 이름이 표시됩니다.

## 데이터 모델

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "student_id")
private Student selectedStudent;
```

첫 로그인 때는 프로필을 고르지 않아도 되므로 `student_id`는 비어 있을 수 있습니다. 반려(`REJECTED`)되면 다시 신청할 수 있습니다.

## 한계

관리자가 사진만으로 신원을 확신할 수 없다면 별도 확인을 요청해야 합니다. Google 계정 이름이나 한글 이름 입력만으로 동일인임을 증명할 수 없습니다.
