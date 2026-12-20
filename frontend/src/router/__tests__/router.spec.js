import { describe, expect, it } from 'vitest'
import { createTestRouter } from './testRouter'

describe('router', () => {
  it('없는 주소는 첫 화면으로 보낸다', async () => {
    const router = createTestRouter()

    await router.push('/no-such-page')

    expect(router.currentRoute.value.name).toBe('home')
  })

  it('헤더에서 쓰는 화면 이름이 모두 등록되어 있다', () => {
    const router = createTestRouter()

    for (const name of ['home', 'dream-reception', 'bubble-showcase', 'fireplace', 'auction']) {
      expect(router.hasRoute(name)).toBe(true)
    }
  })
})
