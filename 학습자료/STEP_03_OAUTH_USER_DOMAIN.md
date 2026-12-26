# STEP 3 — OAuth User 도메인 설계

## 1. 이번 STEP의 목표

Google·Kakao·Naver에서 인증된 일반 사용자를 애플리케이션 DB에 저장할 도메인 구조를 만듭니다.

가장 중요한 식별 기준은 이메일이 아니라 다음 조합입니다.

```text
OAuthProvider + providerId
```

예를 들어 Google의 사용자 ID가 `123`이고 Kakao의 사용자 ID도 `123`일 수 있으므로 제공자를 반드시 함께 저장해야 합니다.

## 2. 생성한 파일

| 파일 | 역할 |
|---|---|
| `domain/OAuthProvider.java` | `GOOGLE`, `KAKAO`, `NAVER` 정의 |
| `domain/User.java` | OAuth 사용자 Entity |
| `repository/UserRepository.java` | OAuth 사용자 조회와 저장 |
| `service/UserService.java` | 신규 사용자 생성과 기존 사용자 재사용 |
| `service/UserServiceTest.java` | Mockito 기반 Service 단위 테스트 |
| `repository/UserRepositoryTest.java` | H2 기반 JPA Repository 테스트 |

기존 `Role` enum의 `USER`와 `ADMIN`을 그대로 사용합니다.

## 3. 전체 처리 흐름

```text
OAuth Provider 응답
   │
   ├─ provider
   ├─ providerId
   ├─ email
   ├─ name
   └─ profileImageUrl
   │
   ▼
UserService.findOrCreateOAuthUser()
   │
   ▼
UserRepository.findByProviderAndProviderId()
   │
   ├─ 기존 사용자 존재 → 프로필 갱신 후 반환
   │
   └─ 기존 사용자 없음 → Role.USER로 생성 후 저장
```

실제 OAuth 서버 응답을 해석하는 기능은 STEP 4 이후에 이 Service를 호출하게 됩니다.

## 4. Entity 매핑 읽기

```java
@Entity
@Table(
    name = "users",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_user_provider_provider_id",
            columnNames = {"provider", "provider_id"}
        )
    }
)
public class User {
}
```

### @Entity

Java 객체가 JPA에서 관리되는 영속성 Entity임을 표시합니다.

### @Table

실제 DB 테이블 이름과 제약조건을 정의합니다. `user`는 일부 DB에서 예약어일 수 있어 `users`를 사용했습니다.

### @UniqueConstraint

애플리케이션 코드의 중복 검사와 별개로 DB가 마지막 방어선에서 중복 저장을 막습니다.

```text
GOOGLE + 123 → 저장 가능
GOOGLE + 123 → 중복이므로 저장 불가
KAKAO  + 123 → 제공자가 다르므로 저장 가능
```

동시 요청이 들어오면 두 요청이 모두 “사용자 없음”을 확인할 수 있으므로 Service 조회만으로는 중복을 완전히 막을 수 없습니다. DB 유니크 제약이 반드시 필요합니다.

## 5. Enum을 문자열로 저장하는 이유

```java
@Enumerated(EnumType.STRING)
private OAuthProvider provider;

@Enumerated(EnumType.STRING)
private Role role;
```

`EnumType.STRING`은 DB에 `GOOGLE`, `USER`처럼 의미 있는 문자열을 저장합니다.

`EnumType.ORDINAL`은 0, 1 같은 순서를 저장하기 때문에 enum 순서가 바뀌면 기존 데이터의 의미가 달라질 위험이 있습니다. 권한과 Provider처럼 중요한 값은 일반적으로 STRING 방식이 안전합니다.

## 6. 정적 팩터리 메서드

```java
public static User createOAuthUser(...) {
    return new User(
            provider,
            providerId,
            email,
            name,
            profileImageUrl,
            Role.USER
    );
}
```

신규 OAuth 사용자의 기본 권한을 호출자가 임의로 지정하지 못하고 항상 `USER`로 생성되게 했습니다.

장점:

- 생성 의도가 메서드 이름으로 드러납니다.
- 객체 생성 규칙을 한곳에서 관리합니다.
- 신규 OAuth 사용자가 실수로 ADMIN 권한을 받는 것을 방지합니다.
- 유효하지 않은 `provider`와 `providerId`를 생성 시점에 거부합니다.

JPA는 Entity를 조회할 때 기본 생성자가 필요하므로 다음과 같이 외부 사용을 제한한 기본 생성자를 둡니다.

```java
@NoArgsConstructor(access = AccessLevel.PROTECTED)
```

## 7. Spring Data JPA Query Method

```java
Optional<User> findByProviderAndProviderId(
        OAuthProvider provider,
        String providerId
);
```

Spring Data JPA가 메서드 이름을 분석해 다음 의미의 쿼리를 생성합니다.

```sql
select *
from users
where provider = ?
  and provider_id = ?
```

조회 결과가 없을 수 있으므로 `Optional<User>`를 사용합니다.

## 8. Service와 트랜잭션

```java
@Service
@Transactional(readOnly = true)
public class UserService {

    @Transactional
    public User findOrCreateOAuthUser(...) {
    }
}
```

클래스 기본값은 읽기 전용이고, 저장과 수정이 필요한 메서드에만 쓰기 트랜잭션을 적용했습니다.

기존 사용자의 프로필을 변경한 뒤 `save()`를 다시 호출하지 않은 이유는 JPA Dirty Checking 때문입니다. 트랜잭션 안에서 조회된 영속 Entity의 필드가 변경되면 트랜잭션 종료 시 JPA가 변경 내용을 감지해 UPDATE를 실행합니다.

## 9. 이메일로 사용자를 식별하지 않는 이유

이메일은 다음 이유로 OAuth 사용자 식별키로 적합하지 않습니다.

- Provider에 따라 이메일이 제공되지 않을 수 있습니다.
- 사용자가 이메일을 변경할 수 있습니다.
- 서로 다른 Provider가 같은 이메일을 반환할 수 있습니다.
- 이메일 공개 동의를 철회할 수 있습니다.

Provider가 보장하는 고유 ID인 `providerId`와 Provider 종류를 함께 사용해야 합니다.

## 10. 단위 테스트와 Repository 테스트의 차이

### UserServiceTest

Mockito로 `UserRepository`를 가짜 객체로 교체합니다.

검증 항목:

- 신규 사용자 생성
- 신규 사용자 기본 권한은 USER
- 기존 사용자 재사용
- 기존 프로필 정보 갱신
- Provider가 다르면 별도 사용자 생성
- null Provider 거부
- 공백 providerId 거부

DB를 실행하지 않기 때문에 Service의 분기와 비즈니스 규칙을 빠르게 검증할 수 있습니다.

### UserRepositoryTest

`@DataJpaTest`로 실제 JPA 매핑과 H2 DB를 사용합니다.

검증 항목:

- Query Method가 올바르게 동작하는지
- 복합 유니크 제약이 실제 DB에서 동작하는지
- Provider가 다를 때 같은 providerId를 저장할 수 있는지

Spring Data의 기본 `save()` 자체를 테스트하는 것이 아니라 직접 정의한 조회와 제약조건을 검증합니다.

## 11. 테스트 중 발견한 Dialect 문제

첫 Repository 테스트에서는 다음 흐름으로 실패했습니다.

```text
MariaDBDialect
   │
   ▼
ENGINE=InnoDB가 포함된 DDL 생성
   │
   ▼
일반 H2가 해당 문법을 해석하지 못함
   │
   ▼
users 테이블 생성 실패
```

테스트 설정에 H2 Dialect를 명시해 해결했습니다.

```properties
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
```

이 사례에서 기억할 점:

- Dialect는 Hibernate가 DB별 SQL을 생성하는 기준입니다.
- 운영 DB와 테스트 DB가 다르면 SQL 문법 차이가 발생할 수 있습니다.
- H2 테스트 통과만으로 MariaDB 완전 호환을 보장하지는 않습니다.
- 중요한 쿼리는 향후 Testcontainers로 MariaDB 통합 테스트를 추가할 수 있습니다.

## 12. 면접 대비 질문

### Q1. OAuth 사용자를 이메일로 식별하면 안 되는 이유는 무엇인가요?

이메일은 제공되지 않거나 변경될 수 있고 Provider 간 중복될 수 있습니다. Provider가 보장하는 `providerId`와 Provider 종류의 조합을 사용해야 합니다.

### Q2. Service에서 중복 조회하는데 DB 유니크 제약도 필요한 이유는 무엇인가요?

동시 요청에서는 여러 트랜잭션이 동시에 데이터가 없다고 판단할 수 있습니다. DB 유니크 제약이 최종적으로 중복 저장을 방지합니다.

### Q3. `EnumType.STRING`과 `ORDINAL`의 차이는 무엇인가요?

STRING은 enum 이름을 저장하고 ORDINAL은 순서를 저장합니다. ORDINAL은 enum 순서 변경 시 기존 데이터 의미가 바뀔 수 있어 중요한 도메인 값에는 위험합니다.

### Q4. JPA Dirty Checking이 무엇인가요?

영속 상태 Entity의 변경을 JPA가 감지해 트랜잭션 커밋 시점에 UPDATE SQL을 자동 실행하는 기능입니다.

### Q5. `@DataJpaTest`와 Mockito 단위 테스트의 차이는 무엇인가요?

Mockito 테스트는 DB 없이 Service 로직을 빠르게 검증하고, `@DataJpaTest`는 실제 JPA 매핑·쿼리·제약조건을 DB와 함께 검증합니다.

### Q6. Dialect의 역할은 무엇인가요?

Hibernate가 대상 DB에 맞는 DDL과 SQL 문법을 생성할 수 있도록 DB별 차이를 알려주는 설정입니다.

### Q7. Entity에 무분별한 Setter를 두지 않는 이유는 무엇인가요?

객체 상태가 어떤 이유로 변경되는지 알기 어려워지고 도메인 규칙을 우회할 수 있기 때문입니다. 의미 있는 생성·변경 메서드로 상태 변경을 제한하면 규칙을 유지하기 쉽습니다.

## 13. 직접 해볼 실습

1. `OAuthProvider`에 임시 Provider를 추가하고 Repository 테스트를 실행합니다.
2. 유니크 제약을 잠시 제거한 뒤 중복 저장 테스트가 어떻게 달라지는지 확인합니다.
3. `EnumType.STRING`을 `ORDINAL`로 변경했을 때 생성되는 컬럼을 비교합니다.
4. 기존 사용자 프로필 갱신 시 발생하는 UPDATE SQL을 로그에서 확인합니다.
5. `findByProviderAndProviderId`의 메서드 이름을 잘못 변경하고 애플리케이션 시작 오류를 확인합니다.

## 14. STEP 4와의 연결

STEP 4에서는 Google OAuth2 로그인을 구현합니다.

Google이 반환한 다음 정보를 현재 도메인에 연결합니다.

```text
sub     → providerId
email   → email
name    → name
picture → profileImageUrl
```

```text
provider = GOOGLE
providerId = Google 응답의 sub
```

Custom OAuth2 사용자 서비스는 Google 응답을 해석한 뒤 이번 STEP에서 만든 `UserService.findOrCreateOAuthUser()`를 호출합니다.

## 15. 완료 체크리스트

- [x] User Entity 생성
- [x] OAuthProvider enum 생성
- [x] 기존 Role enum 재사용
- [x] provider + providerId 복합 유니크 제약
- [x] UserRepository 생성
- [x] UserService 생성
- [x] 신규 사용자의 기본 권한 USER 적용
- [x] Service 단위 테스트
- [x] Repository 테스트
- [x] 잘못된 입력 테스트
- [x] 테스트 전용 H2 Dialect 설정
- [x] 전체 테스트 성공 (`BUILD SUCCESSFUL`)
