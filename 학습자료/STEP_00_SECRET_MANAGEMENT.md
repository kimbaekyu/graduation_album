# STEP 0 — 민감정보 제거와 외부 설정

## 1. 이번 STEP의 목표

애플리케이션 코드에 직접 들어 있던 DB 계정과 관리자 계정을 실행 환경 밖으로 분리합니다.

핵심은 **설정값과 소스코드의 생명주기를 분리하는 것**입니다. 소스코드는 여러 환경에서 동일하게 사용하지만, 비밀번호와 경로는 로컬·테스트·NAS 운영 환경마다 달라야 합니다.

## 2. 변경한 파일

| 파일 | 역할 |
|---|---|
| `src/main/resources/application.yaml` | 환경변수를 Spring 설정값으로 연결 |
| `AdminAuthController.java` | 관리자 계정을 하드코딩하지 않고 설정으로 주입받음 |
| `scripts/import-nas-db.ps1` | DB 가져오기 스크립트의 계정 정보를 환경변수로 전환 |
| `.gitignore` | `.env`, 로컬 설정, DB 덤프가 Git에 포함되는 것을 방지 |
| `.env.example` | 필요한 환경변수 이름과 형식을 예시로 제공 |
| `src/test/resources/application.properties` | 테스트 전용 DB와 관리자 더미 값 제공 |

## 3. 설정이 주입되는 흐름

```text
Windows 환경변수
  ├─ DB_URL / DB_USERNAME / DB_PASSWORD
  ├─ ADMIN_USERNAME / ADMIN_PASSWORD
  └─ MEDIA_BASE_PATH
           │
           ▼
application.yaml의 ${...} 자리표시자
           │
           ▼
Spring Environment
           │
           ▼
@Value를 통한 생성자 주입
           │
           ▼
AdminAuthController
```

## 4. 실제 코드 읽기

### 환경변수 자리표시자

```yaml
spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

app:
  admin:
    username: ${ADMIN_USERNAME}
    password: ${ADMIN_PASSWORD}
```

`${DB_PASSWORD}`는 YAML에 비밀번호를 저장한다는 뜻이 아닙니다. Spring이 실행될 때 같은 이름의 환경변수를 찾아 값을 채웁니다. 값이 없다면 애플리케이션 시작 단계에서 오류가 발생하므로 잘못된 설정을 빠르게 발견할 수 있습니다.

### 생성자 주입

```java
public AdminAuthController(
        @Value("${app.admin.username}") String adminUsername,
        @Value("${app.admin.password}") String adminPassword) {
    this.adminUsername = adminUsername;
    this.adminPassword = adminPassword;
}
```

생성자 주입의 장점은 객체가 만들어질 때 필요한 값이 모두 준비된다는 점입니다. 필드 주입보다 의존성이 명확하고 테스트하기 쉽습니다.

현재는 STEP 0 범위라 기존 세션 로그인 흐름을 유지합니다. 평문 비교와 직접 세션 인증은 STEP 2에서 Spring Security와 BCrypt로 교체합니다.

### 테스트 설정 분리

`src/test/resources/application.properties`는 테스트 실행 시 메인 설정을 덮어씁니다.

```properties
spring.datasource.url=jdbc:h2:mem:graduation_album_test
app.admin.username=test-admin
app.admin.password=test-password
```

테스트는 실제 MariaDB나 실제 관리자 비밀번호에 의존하지 않습니다. 따라서 개발자의 PC나 CI에서도 같은 결과를 얻을 수 있습니다.

## 5. 꼭 알아야 할 Spring 개념

### Externalized Configuration

Spring Boot는 설정을 코드 밖에서 공급할 수 있습니다. 대표적인 공급원은 다음과 같습니다.

- `application.yaml`
- 프로파일별 설정 파일
- 운영체제 환경변수
- JVM 시스템 프로퍼티
- 명령행 인자

우선순위가 높은 설정 소스가 낮은 설정을 덮어씁니다. 운영 비밀값은 Git에 저장되는 파일보다 환경변수나 Secret 관리 시스템에서 공급하는 것이 안전합니다.

### 프로파일과 테스트 격리

운영 MariaDB를 테스트에서 그대로 사용하면 데이터가 변경되거나 테스트가 실행 환경에 따라 실패할 수 있습니다. 이 프로젝트는 테스트에서 인메모리 H2를 사용해 운영 데이터와 테스트 데이터를 격리합니다.

### 의존성 주입

Controller가 환경변수를 직접 조회하지 않고 Spring으로부터 설정값을 전달받습니다. 이를 통해 객체는 값의 출처를 몰라도 되고, 테스트에서는 다른 값을 주입할 수 있습니다.

### Secret과 Git

`.gitignore`는 아직 추적되지 않은 파일이 새로 커밋되는 것을 막습니다. 이미 커밋된 비밀정보는 `.gitignore`만 추가해도 과거 이력에서 사라지지 않습니다. 이 경우 비밀번호를 즉시 교체하고 필요하면 Git 이력을 정리해야 합니다.

## 6. 로컬 실행 준비

`.env.example`은 설명서이며 Spring Boot가 자동으로 읽는 실제 설정 파일이 아닙니다. PowerShell 세션에서 환경변수를 지정하거나 IDE 실행 설정에 등록해야 합니다.

```powershell
$env:DB_URL = "jdbc:mariadb://localhost:3306/elementary_album"
$env:DB_USERNAME = "본인의 로컬 DB 사용자"
$env:DB_PASSWORD = "본인의 로컬 DB 비밀번호"
$env:ADMIN_USERNAME = "새 관리자 아이디"
$env:ADMIN_PASSWORD = "새 관리자 비밀번호"
$env:MEDIA_BASE_PATH = "C:/Dev/새 폴더/data"
```

실제 값이 들어간 명령이나 `.env` 파일은 Git에 커밋하지 않습니다.

## 7. 테스트가 확인하는 것

`GraduationAlbumApplicationTests.contextLoads()`는 다음을 한꺼번에 확인하는 가장 기본적인 통합 테스트입니다.

- Spring ApplicationContext 생성 성공
- YAML 및 테스트 설정 해석 성공
- Bean 생성과 의존성 주입 성공
- 테스트용 H2 연결과 JPA 초기화 성공

테스트 명령:

```powershell
.\gradlew.bat test
```

## 8. 면접 대비 질문

### Q1. 비밀번호를 `application.yaml`에 저장하면 왜 안 되나요?

Git 이력, 코드 리뷰, 빌드 산출물 등에 비밀번호가 노출될 수 있고 환경마다 다른 값을 안전하게 관리하기 어렵기 때문입니다.

### Q2. `.gitignore`를 추가하면 이미 커밋한 비밀번호도 삭제되나요?

아닙니다. 앞으로 새로 추적되는 것을 막을 뿐입니다. 이미 노출된 값은 교체하고 Git 이력에서도 제거해야 합니다.

### Q3. 환경변수의 장점은 무엇인가요?

동일한 애플리케이션 바이너리를 여러 환경에서 사용할 수 있고, 환경별 설정과 민감정보를 소스코드로부터 분리할 수 있습니다.

### Q4. 생성자 주입을 선호하는 이유는 무엇인가요?

필수 의존성이 명확하고 객체를 불완전한 상태로 만들기 어려우며 단위 테스트에서 값을 전달하기 쉽기 때문입니다.

### Q5. 테스트에서 운영 DB를 사용하지 않는 이유는 무엇인가요?

운영 데이터 손상 위험을 없애고 테스트를 빠르고 반복 가능하며 독립적으로 만들기 위해서입니다.

## 9. 직접 해볼 실습

1. `ADMIN_USERNAME` 환경변수를 일부러 제거하고 실행 오류를 확인합니다.
2. 테스트 설정의 관리자 더미 값을 변경하고 `contextLoads()`가 계속 통과하는지 확인합니다.
3. `application.yaml`에서 환경변수가 주입되는 순서를 본인의 말로 설명합니다.
4. `git status --short`로 `.env`와 `work` 폴더가 추적되지 않는지 확인합니다.

## 10. STEP 1과의 연결

STEP 0에서는 자격증명의 **저장 위치**를 안전하게 바꿨습니다. STEP 1에서는 Spring Security 필터 체인을 추가해 URL 접근 정책을 중앙에서 관리합니다. STEP 2에서는 현재 관리자 비밀번호 비교와 세션 처리를 BCrypt 기반 Form Login으로 교체합니다.

## 11. 완료 체크리스트

- [x] 메인 설정에서 실제 DB 계정 제거
- [x] 관리자 계정 하드코딩 제거
- [x] DB 가져오기 스크립트의 비밀번호 하드코딩 제거
- [x] `.env`와 DB 작업 파일 Git 제외
- [x] 테스트 전용 설정 구성
- [x] 전체 테스트 통과 확인 (`BUILD SUCCESSFUL`)
- [ ] 노출됐던 실제 비밀번호 교체
