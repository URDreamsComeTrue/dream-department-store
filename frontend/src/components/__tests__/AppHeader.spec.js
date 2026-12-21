import { afterEach, describe, expect, it } from 'vitest'
import { resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import AppHeader from '@/components/AppHeader.vue'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { mountWithPlugins, settle } from './testMount'

describe('AppHeader', () => {
  afterEach(resetTransport)

  it('네 개의 층 메뉴를 시안 순서대로 보여 준다', async () => {
    const { wrapper } = await mountWithPlugins(AppHeader)

    const labels = wrapper.findAll('nav a').map((link) => link.text())

    expect(labels).toEqual(['오늘의 꿈', '방울 진열장', '꿈 벽난로', '특별관'])
    wrapper.unmount()
  })

  it('지금 있는 화면의 메뉴만 강조한다', async () => {
    const { wrapper } = await mountWithPlugins(AppHeader, { path: '/shop' })

    const active = wrapper.findAll('nav a.active').map((link) => link.text())

    expect(active).toEqual(['방울 진열장'])
    wrapper.unmount()
  })

  it('비로그인이면 로그인 버튼이 로그인 창을 연다', async () => {
    const { wrapper } = await mountWithPlugins(AppHeader)

    await wrapper.get('.login-btn').trigger('click')

    expect(useAuthDialogStore().isOpen).toBe(true)
    expect(wrapper.find('[data-testid="wallet"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('로그인하면 별빛 잔액, 출석 전 점, 내 계정 메뉴를 보여 준다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(AppHeader)
    await useSessionStore().login({ loginIdOrEmail: 'test_buyer', password: 'test1234' })
    await settle()

    const wallet = wrapper.get('[data-testid="wallet"]')
    expect(wallet.text()).toContain('500 별빛')
    expect(wallet.find('.dot').exists()).toBe(true)

    await wrapper.get('.profile-btn').trigger('click')
    const menu = wrapper.findAll('.profile-drop a, .profile-drop button').map((item) => item.text())
    expect(menu).toEqual(['마이페이지', '별빛 수첩', '로그아웃'])
    wrapper.unmount()
  })
})
