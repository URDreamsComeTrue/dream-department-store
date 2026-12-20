# 몽상백화점 (Dream Department Store)

꿈을 기록하고, 길몽/흉몽으로 분류하고, 길몽을 "꿈 방울"로 주고받는 픽셀아트 웹 서비스입니다. SSAFY 최종 프로젝트.

- `backend/` Spring Boot API 서버
- `frontend/` Vue 웹 클라이언트
- `docs/` 기획 요약, 용어집, ERD, 브랜치 전략

## 로컬 MySQL (Docker)

팀원마다 같은 MySQL 8.4와 테이블 구조로 개발합니다. DB 데이터는 각자 컴퓨터에 저장되며 자동 공유되지 않습니다. Docker Desktop을 실행한 뒤 저장소 루트에서 아래 명령을 사용하세요.

```bash
cp .env.example .env
# .env의 비밀번호 두 개를 각자 설정
docker compose up -d mysql
docker compose ps
```

MySQL이 `healthy`가 되면 `backend/src/main/resources/schema.sql`이 만든 `mongsang` 데이터베이스의 테이블을 사용할 수 있습니다. 스키마는 **빈 Docker 볼륨을 처음 만들 때만** 자동 적용됩니다. 기존 볼륨에 파일 변경이 자동 반영되지는 않으며, 이후 스키마 변경은 별도 마이그레이션으로 관리해야 합니다.

백엔드를 실행할 때는 `backend/src/main/resources/application-local.example.yml`을 같은 위치의 `application-local.yml`로 복사하고, 비밀번호를 `.env`의 `MYSQL_PASSWORD`와 같게 설정하세요. 포트를 바꿨다면 JDBC URL의 포트도 맞춰 주세요. 이 두 파일(`.env`, `application-local.yml`)은 커밋하지 않습니다.

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

DB 상태는 `docker compose ps`로 확인하고, 중지는 `docker compose down`을 사용합니다. `down`은 DB 볼륨을 보존합니다. **`docker compose down -v`는 로컬 DB 데이터를 삭제하므로 초기화할 때만 사용하세요.** 백엔드 통합 테스트는 별도의 Testcontainers MySQL을 사용합니다.
