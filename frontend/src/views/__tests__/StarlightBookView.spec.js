import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { loginAs, resetTransport, TEST_NOW, useTestServer } from '@/api/mock/__tests__/testServer'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import { useSessionStore } from '@/stores/session'
import StarlightBookView from '@/views/StarlightBookView.vue'

async function flush() {
  await vi.advanceTimersByTimeAsync(0)
}

async function mountBook() {
  const { server, state } = useTestServer()
  await loginAs(server, 'test_buyer')
  const mounted = await mountWithPlugins(StarlightBookView, { path: '/starlight' })
  await useSessionStore().load()
  await flush()
  return { ...mounted, server, state }
}

describe('StarlightBookView', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.setSystemTime(TEST_NOW)
    window.localStorage.clear()
  })

  afterEach(() => {
    vi.useRealTimers()
    resetTransport()
  })

  it('출석하면 달력에 별이 찍히고 잔액과 내역이 바뀐다', async () => {
    const { wrapper } = await mountBook()
    expect(wrapper.get('[data-testid="calendar-title"]').text()).toBe('2026년 12월')

    await wrapper.get('.check-in').trigger('click')
    await flush()

    expect(useSessionStore().me).toMatchObject({ balance: 510, checkedInToday: true })
    expect(wrapper.get('[aria-label="2026-12-21 출석 완료"]').text()).toContain('✦')
    expect(wrapper.get('.check-in').text()).toBe('오늘 출석 완료')
    expect(wrapper.get('[data-testid="ledger"] li').text()).toContain('출석')
    wrapper.unmount()
  })

  it('게임을 시작하기 전에도 바구니가 바닥 가운데에 놓여 있다', async () => {
    const { wrapper } = await mountBook()

    expect(wrapper.get('.game-basket').classes()).toContain('idle')
    await wrapper.get('.start-game').trigger('click')
    expect(wrapper.get('.game-basket').classes()).not.toContain('idle')
    wrapper.unmount()
  })

  it('30초를 채우면 잡은 별빛만큼 받고 남은 횟수가 준다', async () => {
    const { wrapper, state } = await mountBook()

    await wrapper.get('.start-game').trigger('click')
    expect(wrapper.find('.stop-game').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(30_000)
    await flush()

    expect(state().starCatcherPlays).toHaveLength(1)
    expect(wrapper.text()).toContain('오늘 남은 횟수 2/3')
    expect(wrapper.find('.start-game').exists()).toBe(true)
    wrapper.unmount()
  })

  it('중간에 멈추면 횟수를 쓰지 않는다', async () => {
    const { wrapper, state } = await mountBook()

    await wrapper.get('.start-game').trigger('click')
    await vi.advanceTimersByTimeAsync(5_000)
    await wrapper.get('.stop-game').trigger('click')
    await flush()

    expect(state().starCatcherPlays).toHaveLength(0)
    expect(wrapper.text()).toContain('게임을 멈췄어요')
    expect(vi.getTimerCount()).toBe(0)
    wrapper.unmount()
  })

  it('게임 중에 화면을 떠나면 타이머가 모두 멈춘다', async () => {
    const { wrapper } = await mountBook()
    await wrapper.get('.start-game').trigger('click')
    await vi.advanceTimersByTimeAsync(1_000)

    wrapper.unmount()
    await flush()

    expect(vi.getTimerCount()).toBe(0)
  })
})
