import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createTestRouter } from '@/router/__tests__/testRouter'

/**
 * 라우터와 Pinia를 붙여서 컴포넌트를 띄웁니다. Teleport는 제자리에 그려서 모달 안도 찾을 수 있게 합니다.
 * @param {object} component
 * @param {{ path?: string, props?: object }} [options]
 */
export async function mountWithPlugins(component, { path = '/', props = {} } = {}) {
  const router = createTestRouter()
  await router.push(path)
  const pinia = createPinia()
  setActivePinia(pinia)
  const wrapper = mount(component, {
    props,
    global: { plugins: [router, pinia], stubs: { teleport: true } },
  })
  return { wrapper, router, pinia }
}

/** 목업 서버 응답(Promise)과 화면 갱신이 끝날 때까지 기다립니다. */
export async function settle() {
  for (let i = 0; i < 5; i += 1) {
    await new Promise((resolve) => setTimeout(resolve, 0))
  }
}
