# frontend 규칙 (Vue)

루트 `CLAUDE.md`의 공통 규칙도 함께 따릅니다. 프론트 스택은 아직 잠정이며, 확정되면 이 파일을 먼저 고칩니다.

## 기술 스택 (잠정)

Vue 3 (Composition API, `<script setup>`), Vite, Vue Router, Pinia, axios, Vitest, ESLint + Prettier

## 폴더 구조

```
src/
├── api/          백엔드 호출 함수 (도메인별 파일: dreamApi.js, bubbleApi.js ...)
├── components/   재사용 컴포넌트 (PixelButton.vue 등)
├── views/        페이지 단위 컴포넌트 (BubbleShowcaseView.vue 등)
├── stores/       Pinia 스토어 (도메인별)
├── router/
└── assets/       픽셀아트 이미지, 폰트(Galmuri, SIL OFL)
```

## 참고 문서

- 화면 목록(Sxx)과 화면별 동작은 `docs/PROJECT_FUNCTIONAL_SPEC.md`, 서버 호출 경로와 응답 형식은 `docs/API_SPEC_Java21_Spring_Vue.md`를 따릅니다.

## 규칙

- 화면/컴포넌트 이름은 `docs/glossary.md`의 영문 용어를 씁니다. (방울 진열장 = `BubbleShowcaseView`)
- 컴포넌트 파일 이름은 PascalCase이고 프로젝트 전체에서 유일해야 합니다.
- 서버 호출은 `src/api/`에서만 합니다. 컴포넌트에서 axios를 직접 쓰지 않습니다.
- 별빛 잔액, 방울 판매 여부 같은 값은 화면에서 계산하지 않고 서버 응답을 믿습니다. (중복 클릭으로 두 번 구매되지 않게 버튼은 요청 중 비활성화)
- `setInterval`, `addEventListener`는 `onUnmounted`에서 정리합니다. (메모리 누수 방지)
- 커밋 전에 `console.log`를 지웁니다.

## 명령

```
npm install
npm run dev
npm run lint
npm run test
```
