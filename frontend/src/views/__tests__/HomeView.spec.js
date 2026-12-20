import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import HomeView from '@/views/HomeView.vue'
import { createTestRouter } from '@/router/__tests__/testRouter'

describe('HomeView', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('첫 화면 제목, 이동 버튼, 이용 규칙 세 가지를 보여 준다', async () => {
    const router = createTestRouter()
    await router.push('/')
    const wrapper = mount(HomeView, { global: { plugins: [router] } })

    expect(wrapper.get('h1').text()).toContain('꿈백화점이 열려요')
    const buttons = wrapper.findAll('.hero-copy .btns a')
    expect(buttons.map((link) => link.attributes('href'))).toEqual(['/dream', '/shop'])
    expect(wrapper.findAll('.rule')).toHaveLength(3)
    wrapper.unmount()
  })
})
