---
name: new-domain-api
description: 몽상백화점 backend에 새 도메인 API(Controller, Service, Mapper, XML, DTO, 테스트)를 팀 규칙대로 만든다. "새 API 만들어줘", "OO 기능 백엔드 추가" 같은 요청에 사용.
---

# 새 도메인 API 만들기

`backend/CLAUDE.md` 규칙을 따르는 API 한 개를 Controller부터 테스트까지 만든다.

## 0. 시작 전에 사용자에게 설명

무엇을 만들지(엔드포인트, 바뀌는 테이블, 비즈니스 규칙), 왜 그렇게 나누는지 한국어로 먼저 설명한다.
기획이 애매하면 `docs/planning-summary.md`의 "아직 정해지지 않은 것"을 확인하고, 가정한 내용을 말한다.

## 1. 이름 정하기

- `docs/glossary.md`에서 영문 용어를 찾는다. 없으면 먼저 용어집에 추가한다.
- 만들 클래스 이름이 이미 있는지 확인한다: `git ls-files | grep -i <이름>`
- 이름 규칙: `{Domain}Controller`, `{Domain}Service`, `{Domain}Mapper`, `{Domain}{Action}Request`, `{Domain}Response`

## 2. 만들 파일 (순서대로)

1. 테이블이 필요하면 `backend/src/main/resources/schema.sql`과 `docs/erd.md`를 함께 고친다.
2. `domain/` 도메인 객체, 상태 enum
3. `mapper/XxxMapper.java` 인터페이스 (`@Mapper`, 파라미터마다 `@Param`)
4. `src/main/resources/mapper/<domain>/XxxMapper.xml` (`#{}`만 사용, `SELECT *` 금지)
5. `dto/` 요청/응답 record (요청에는 `@NotBlank` 등 검증)
6. `service/XxxService.java` (`@Transactional`, 다른 도메인은 그 도메인 Service 호출)
7. `controller/XxxController.java` (`@Valid`, Response DTO 반환, 사용자 식별은 `RequestHeaders.MEMBER_ID`)
8. 새 오류는 `common/exception/ErrorCode`에 추가
9. 숫자 규칙은 `common/policy`에 상수로

## 3. 동시성 체크

같은 행을 여러 요청이 동시에 바꿀 수 있는가? (잔액, 재고, 하루 한 번, 한 사람만)
그렇다면 `backend/CLAUDE.md`의 동시성 규칙 중 하나를 고르고, 이유를 주석과 설명에 남긴다.

## 4. 테스트 (필수)

| 파일 | 내용 |
| --- | --- |
| `XxxServiceTest` | Mockito 단위 테스트: 정상, 각 예외 케이스 |
| `XxxMapperTest` | `@MapperTest`: SQL이 실제 MySQL에서 의도대로 동작 |
| `XxxControllerTest` | `@WebMvcTest`: 상태 코드, JSON 형식, 검증 실패 400 |
| `XxxConcurrencyTest` | 3단계에서 동시성이 있다고 판단했으면 `@IntegrationTest` + `ConcurrentExecutor` |

테스트 데이터를 넣는 도우미는 `support/TestFixtureInserter` 한 곳에 모은다. 아직 없으면 이 이름으로 새로 만들고(JdbcTemplate으로 INSERT 후 id를 돌려주는 메서드), 이미 있으면 거기에 메서드를 추가한다.

## 5. 검증

`cd backend && ./mvnw verify`가 통과할 때까지 고친다. 통과 결과와 함께, 만든 파일 목록과 각 파일의 역할을 사용자에게 설명한다.
