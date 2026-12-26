# STEP 14. MediaController 회귀 테스트

> 상태: 완료. 사진·손편지·영상 응답, 반별 접근 권한, 파일 누락과 안전한 경로 검증을 자동 테스트로 확인했습니다.

## 이번 단계의 목표

NAS 또는 로컬 디스크의 파일을 DB 상대경로로 찾아 전달하는 미디어 기능이 이후 수정으로 다시 깨지지 않도록 회귀 테스트를 만듭니다.

검증 대상은 다음 여섯 종류입니다.

- 교사 개인 사진
- 학생 개인 사진
- 학생 손편지 사진
- 반 단체 사진
- 교사 영상편지
- 학생 단체 영상편지

## 요청 흐름

```text
브라우저의 /media/** 요청
  → Spring Security: 로그인과 ROLE 확인
  → AlbumAccessGuard: 해당 반 초대 권한 확인
  → DB: 학생·교사·반과 상대경로 조회
  → 미디어 루트 안의 실제 파일인지 검증
  → image/jpeg 또는 video/mp4 응답
```

## 이번 테스트에서 보강한 문제

### 1. 교사와 반의 지연 로딩

테스트 설정은 `spring.jpa.open-in-view=false`입니다. Repository 조회가 끝난 뒤 LAZY 관계인 `teacher.classroom`을 읽으면 영속성 컨텍스트가 닫혀 오류가 발생할 수 있습니다.

`TeacherRepository.findById()`에 `@EntityGraph(attributePaths = "classroom")`를 적용해 교사와 반을 한 조회 범위에서 함께 가져옵니다.

### 2. 학생 URL의 반 번호 불일치

다음 URL의 `classNum`과 실제 학생의 반이 다르면 404를 반환합니다.

```text
/media/photo/students/{classNum}/{studentId}
```

예를 들어 1반 학생 ID를 `/students/2/{id}` 형태로 요청해도 파일을 반환하지 않습니다. URL 의미와 실제 데이터가 일치해야 브라우저 캐시와 접근 제어를 예측하기 쉽습니다.

### 3. 미디어 루트 밖 파일 접근 방지

DB 경로가 `../secret.txt`처럼 저장돼도 설정된 `app.media.base-path` 밖의 파일을 읽으면 안 됩니다.

```java
Path mediaRoot = Path.of(basePath).toAbsolutePath().normalize();
Path candidate = mediaRoot.resolve(storedPath).normalize();

if (!candidate.startsWith(mediaRoot)) {
    return ResponseEntity.notFound().build();
}
```

파일이 존재한 뒤에는 `toRealPath()`도 비교합니다. 이렇게 하면 심볼릭 링크가 미디어 폴더 밖을 가리키는 경우도 차단할 수 있습니다.

## 회귀 테스트 구성

`MediaControllerRegressionTest`는 `build/media-regression-test` 아래에 테스트 파일을 만들고, H2 DB에는 그 파일의 상대경로를 저장합니다.

검증 내용:

- ADMIN은 여섯 종류의 미디어를 모두 조회 가능
- 사진은 `image/jpeg`, 영상은 `video/mp4`
- 응답 본문이 원래 파일 바이트와 같음
- `Cache-Control`에 `no-cache` 포함
- 초대 권한 없는 USER는 403
- `AlbumAccess` 부여 후 같은 USER는 200
- URL 반 번호와 학생 반이 다르면 404
- 파일이 없으면 404
- 실제로 루트 밖 파일이 존재해도 `../` 경로 요청은 404

## 테스트용 파일과 운영 파일 분리

테스트에서는 `@DynamicPropertySource`를 사용해 `app.media.base-path`를 별도 테스트 폴더로 교체합니다. 따라서 로컬의 실제 졸업앨범 사진과 영상은 읽거나 변경하지 않습니다.

## 실행 명령

미디어 회귀 테스트만 실행:

```powershell
.\gradlew.bat test --tests "*MediaControllerRegressionTest"
```

전체 테스트:

```powershell
.\gradlew.bat test
```

## 면접 대비

### 회귀 테스트란 무엇인가요?

이미 정상 동작하던 기능이 새로운 변경으로 다시 고장 나지 않았는지 확인하는 테스트입니다. 이번 테스트는 미디어 종류별 정상 응답뿐 아니라 과거에 발생하기 쉬운 파일 누락·권한·경로 문제를 계속 검증합니다.

### `normalize()`만으로 경로 조작을 완전히 막을 수 있나요?

문자열의 `..` 정리에는 도움이 되지만 심볼릭 링크가 루트 밖을 가리킬 수 있습니다. 존재하는 파일은 `toRealPath()`로 실제 경로를 확인한 뒤 실제 미디어 루트로 시작하는지 다시 비교해야 합니다.

### OS 파일을 테스트할 때 실제 NAS를 사용하면 안 되는 이유는 무엇인가요?

NAS 상태와 네트워크에 따라 테스트가 불안정해지고 실제 파일을 변경할 위험이 있습니다. 임시 또는 빌드 전용 폴더와 H2를 사용하면 테스트가 독립적이고 반복 가능해집니다.

## 권장 모델

`GPT-5.6 Sol / High`
