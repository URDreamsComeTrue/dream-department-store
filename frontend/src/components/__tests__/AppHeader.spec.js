import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import AppHeader from '@/components/AppHeader.vue'
import { createTestRouter } from '@/router/__tests__/testRouter'

async function mountHeaderAt(path) {
  const router = createTestRouter()
  await router.push(path)
  return mount(AppHeader, { global: { plugins: [router] } })
}

describe('AppHeader', () => {
  it('네 개의 층 메뉴를 시안 순서대로 보여 준다', async () => {
    const wrapper = await mountHeaderAt('/')

    const labels = wrapper.findAll('nav a').map((link) => link.text())

    expect(labels).toEqual(['오늘의 꿈', '방울 진열장', '꿈 벽난로', '특별관'])
  })

  it('지금 있는 화면의 메뉴만 강조한다', async () => {
    const wrapper = await mountHeaderAt('/shop')

    const active = wrapper.findAll('nav a.active').map((link) => link.text())

    expect(active).toEqual(['방울 진열장'])
  })
})
