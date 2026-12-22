# frontend 규칙 (Vue)

루트 `CLAUDE.md`의 공통 규칙도 함께 따릅니다. 스택이 바뀌면 이 파일을 먼저 고칩니다.

## 기술 스택

Vue 3.5 (Composition API, `<script setup>`), Vite 8, Vue Router 5, Pinia, Vitest 5 + Vue Test Utils(jsdom), oxlint + ESLint, Prettier, 폰트 Galmuri(npm 패키지로 설치, SIL OFL)
서버 호출은 브라우저 기본 `fetch`로 합니다(`src/api/httpTransport.js`, axios는 쓰지 않음). Node는 `package.json`의 `engines`(22.18 이상)를 따릅니다.

화면 시안은 단일 HTML 파일로 받습니다. 시안을 옮길 때는 화면 단위로 `views/`, 반복되는 조각은 `components/`로 나누고, 시안의 전역 스크립트(DOM 직접 조작)는 순수 함수(`utils/`)나 composable로 바꿉니다.

## 폴더 구조

```
src/
├── api/          백엔드 호출 함수 (도메인별 파일: dreamApi.js, bubbleApi.js ...)
├── components/   재사용 컴포넌트 (PixelButton.vue 등)
├── views/        페이지 단위 컴포넌트 (BubbleShowcaseView.vue 등)
├── stores/       Pinia 스토어 (도메인별)
├── composables/  화면 동작 재사용 함수 (useTypewriter.js 등). 타이머, 리스너는 여기서 정리까지 책임짐
├── utils/        DOM 없이 테스트할 수 있는 순수 함수 (pixelSprite.js 등)
├── constants/    기획이 바뀔 수 있는 값, 도트 그림 데이터 (occasions.js, sprites.js)
├── styles/       전역 스타일 (base.css: 색 변수, .pbox, .pbtn 등). 컴포넌트 전용 스타일은 `<style scoped>`
├── router/
└── assets/       픽셀아트 이미지
```

테스트는 대상 파일 옆 `__tests__/` 폴더에 `이름.spec.js`로 둡니다. 라우터가 필요한 컴포넌트 테스트는 `src/router/__tests__/testRouter.js`의 `createTestRouter()`를 씁니다.

## 규칙

- 화면/컴포넌트 이름은 `docs/glossary.md`의 영문 용어를 씁니다. (방울 진열장 = `BubbleShowcaseView`)
- 컴포넌트 파일 이름은 PascalCase이고 프로젝트 전체에서 유일해야 합니다.
- 서버 호출은 `src/api/`에서만 합니다. 컴포넌트에서 `fetch`를 직접 쓰지 않습니다.
- 별빛 잔액, 방울 판매 여부 같은 값은 화면에서 계산하지 않고 서버 응답을 믿습니다. (중복 클릭으로 두 번 구매되지 않게 버튼은 요청 중 비활성화)
- `setInterval`, `addEventListener`는 `onUnmounted`에서 정리합니다. (메모리 누수 방지)
- 커밋 전에 `console.log`를 지웁니다.
- 한국어 문장 줄바꿈: 템플릿에 직접 적은 문장은 빌드할 때 문맥 단위로 자동으로 묶입니다(`src/utils/phraseTemplateTransform.js`). `{{ }}`로 넣는 긴 문장은 `<PhraseText :text="..." />`로 감쌉니다.

## 서버 연결 (실제 백엔드 / 목업)

모든 호출은 `src/api/client.js`의 `request()`를 거치고, 어느 서버로 보낼지는 `src/api/apiMode.js`가 Vite mode로 정합니다.

| 명령 | 대상 | 쓰는 때 |
| --- | --- | --- |
| `npm run dev` | 실제 백엔드 (`/api` -> Vite proxy -> `localhost:8080`) | 평소 개발 |
| `npm run dev:mock` | 브라우저 안 목업 서버 (`src/api/mock`, localStorage) | 백엔드 없이 화면 보기, 시연 |

- 실제 백엔드로 볼 때는 먼저 backend를 켭니다: `cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,demo` (체험 계정 test_buyer / test1234)
- 목업 모드 체험 계정도 test_buyer / test1234 입니다. 목업 데이터를 처음으로 되돌리려면 브라우저 localStorage의 `mongsang-mock-db-v1`을 지웁니다.
- 테스트(Vitest)는 `useTestServer()`로 목업 서버를 직접 끼워서 백엔드 없이 돕니다.
- 목업 응답 모양은 백엔드와 같아야 합니다. API를 바꾸면 `src/api/mock/routes`도 같이 고칩니다.
- 소셜 로그인은 fetch가 아니라 페이지 이동입니다(`src/api/socialAuth.js`). 실패하면 백엔드가 `/?socialError=이유`로 돌려보냅니다.

## 명령

```
npm ci            # package-lock.json 그대로 설치
npm run dev       # 개발 서버 (http://localhost:5173), 실제 백엔드 연결
npm run dev:mock  # 개발 서버, 백엔드 없이 목업 서버로
npm run lint      # oxlint + ESLint 검사 (자동 수정은 npm run lint:fix)
npm run test      # Vitest 한 번 실행 (계속 보려면 npm run test:watch)
npm run format    # Prettier로 src 정리
npm run build     # 배포용 빌드 (실제 백엔드용, 목업 코드는 들어가지 않음)
npm run build:mock  # 서버 없이 도는 시연용 빌드
```
