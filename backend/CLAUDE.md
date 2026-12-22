# backend 규칙 (Spring Boot + MyBatis)

루트 `CLAUDE.md`의 공통 규칙도 함께 따릅니다.

## 기술 스택

Java 21, Spring Boot 4.1.x (`pom.xml` 기준 4.1.3), Maven(`./mvnw`), MyBatis, MySQL 8, JUnit 5 + AssertJ + Mockito, Testcontainers, Spotless, ArchUnit

## 패키지 구조: 도메인별로 나눕니다

기능(도메인) 단위로 패키지를 나누고, 그 안에서 계층을 나눕니다. 기본 패키지는 `com.mongsang`입니다.

```
com.mongsang
├── member/       회원
├── dream/        꿈 기록, 길몽/흉몽 분류
├── bubble/       꿈 방울 진열, 구매
├── review/       구매 후기
├── auction/      특별관 경매, 입찰, 자동 마감
├── wallet/       별빛 잔액, 지급/차감 내역, 출석
└── common/       공통 예외, 응답 형식, 설정 (도메인 로직을 넣지 않음)

각 도메인 패키지 안:
<domain>/
├── controller/   XxxController         HTTP 요청/응답만 처리
├── service/      XxxService            비즈니스 규칙, @Transactional
├── mapper/       XxxMapper (interface) SQL 호출
├── domain/       Xxx, XxxStatus        테이블과 1:1인 도메인 객체, enum
└── dto/          XxxCreateRequest, XxxResponse
```

## 계층 규칙 (ArchUnit 테스트로 강제됨)

- 호출 방향은 `Controller -> Service -> Mapper` 한 방향뿐입니다.
- Controller는 Mapper를 직접 부르지 않습니다.
- Service는 Controller를 모릅니다. 다른 도메인이 필요하면 그 도메인의 **Service**를 호출합니다. 남의 Mapper를 직접 부르지 않습니다.
- `@Transactional`은 Service에만 붙입니다.
- Controller는 도메인 객체를 그대로 반환하지 않고 `dto`의 Response로 바꿔서 반환합니다.
- 요청한 회원은 `@LoginMember long memberId`(비회원도 되는 API는 `@LoginMember(required = false) Long memberId`)로 받습니다. 헤더나 세션을 Controller에서 직접 읽지 않습니다. 회원을 알아내는 방법은 `common.web.LoginMemberArgumentResolver` 한 곳에서만 바꿉니다. 세션을 만들고 지우는 일(로그인, 로그아웃, 탈퇴)은 `common.web.LoginSession`으로만 합니다. Controller 테스트는 `support.TestLogin.member(id)`로 로그인한 요청을 만듭니다.

## DTO와 도메인 분리

- `domain/`: DB 테이블과 맞는 객체. 상태를 바꾸는 규칙(예: `bubble.isOnSale()`)을 메서드로 가질 수 있습니다.
- `dto/`: API 입출력 전용. Java `record`로 만들고, 요청은 `XxxCreateRequest`/`XxxUpdateRequest`, 응답은 `XxxResponse`로 이름 짓습니다.
- 요청 검증은 DTO에 `@NotBlank`, `@Size` 등을 붙이고 Controller에서 `@Valid`로 검사합니다.
- 클래스 이름은 프로젝트 전체에서 유일해야 합니다. 도메인 이름을 접두어로 붙여 `BubbleResponse`처럼 짓습니다. (`Response`, `Request` 같은 이름 금지)

## MyBatis 규칙

- Mapper 인터페이스: `com.mongsang.<domain>.mapper.XxxMapper`, `@Mapper` 붙이기
- Mapper XML: `src/main/resources/mapper/<domain>/XxxMapper.xml`, `namespace`는 인터페이스의 전체 이름
- 파라미터는 항상 `#{}`만 씁니다. `${}`는 SQL 인젝션 위험 때문에 **금지**입니다. 정렬 컬럼처럼 꼭 동적이어야 하면 enum으로 받아 XML의 `<choose>`로 분기합니다.
- `SELECT *` 대신 컬럼을 명시합니다.
- DB 컬럼은 `snake_case`, Java 필드는 `camelCase` (`map-underscore-to-camel-case: true`)

## 동시성 규칙 (돈과 재고에 해당하는 것)

별빛 잔액, 방울 구매처럼 "여러 요청이 동시에 같은 행을 바꾸는" 곳은 아래 중 하나로 막습니다. 자바 `synchronized`는 서버가 여러 대면 소용이 없으므로 쓰지 않습니다.

1. **조건부 UPDATE** (기본): `UPDATE bubble SET status='SOLD', buyer_id=#{buyerId} WHERE id=#{id} AND status='ON_SALE'` 실행 후 바뀐 행 수가 0이면 이미 팔린 것으로 처리
2. **잔액 차감**: `UPDATE wallet SET balance = balance - #{amount} WHERE member_id=#{memberId} AND balance >= #{amount}`
3. **비관적 락**: 여러 행을 읽고 판단해야 할 때만 `SELECT ... FOR UPDATE`
4. **유니크 제약**: 하루 한 번 출석, 방울당 후기 하나 같은 규칙은 DB `UNIQUE` 키로 보장하고 `DuplicateKeyException`을 도메인 예외로 바꿉니다.

동시성이 걸린 기능은 `ExecutorService` + `CountDownLatch`로 동시 요청 테스트를 반드시 작성합니다. 테스트 도우미 `support/ConcurrentExecutor`와 `@IntegrationTest`를 쓰면 됩니다.

## 예외와 응답

- 비즈니스 오류는 `common.exception.BusinessException(ErrorCode)`을 던집니다. `ErrorCode` enum에 코드, HTTP 상태, 메시지를 모읍니다.
- `GlobalExceptionHandler`(`@RestControllerAdvice`)가 일관된 JSON으로 바꿉니다.
- `catch (Exception e) {}`처럼 예외를 삼키지 않습니다.

## 로그

- `private static final Logger log = LoggerFactory.getLogger(Xxx.class);` (또는 Lombok `@Slf4j`)
- `System.out.println`, `e.printStackTrace()` 금지, 로그에 이모티콘 금지
- 로그에 비밀번호, 꿈 본문(개인정보) 남기지 않기

## 메모리 누수 주의

- `static` 컬렉션(Map, List)에 요청 데이터를 쌓지 않습니다. 캐시가 필요하면 크기 제한이 있는 캐시를 씁니다.
- 직접 만든 `ExecutorService`는 반드시 `shutdown()` 합니다. 가능하면 스프링 Bean으로 관리합니다.
- `ThreadLocal`을 쓰면 `finally`에서 `remove()` 합니다.

## 테스트 작성 규칙

| 대상 | 방법 | 위치 예시 |
| --- | --- | --- |
| Service | 단위 테스트, Mapper를 Mockito로 대체 | `XxxServiceTest` |
| Mapper(SQL) | `@MybatisTest` + Testcontainers MySQL | `XxxMapperTest` |
| Controller | `@WebMvcTest` + MockMvc | `XxxControllerTest` |
| 동시성 | `@SpringBootTest` + Testcontainers + 스레드 여러 개 | `XxxConcurrencyTest` |
| 아키텍처 | ArchUnit | `ArchitectureTest` |

- 테스트 이름은 한국어 `@DisplayName`으로 무엇을 검증하는지 씁니다.
- given / when / then 주석으로 구분합니다.
- 시간에 의존하는 코드(출석 날짜 등)는 `Clock`을 주입받아 테스트에서 고정합니다. `LocalDate.now()`를 직접 부르지 않습니다.

## 명령

```
./mvnw verify              # 전체 검증 (CI와 동일)
./mvnw spotless:apply      # 포맷 자동 수정
./mvnw test -Dtest=Xxx     # 특정 테스트
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```
