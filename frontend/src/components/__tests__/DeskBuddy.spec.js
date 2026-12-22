import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import DeskBuddy from '@/components/DeskBuddy.vue'

function drawing(wrapper) {
  return wrapper.get('.buddy-sprite').html()
}

describe('DeskBuddy', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('적는 동안 펜이 움직이고, 멈추면 내려놓는다', async () => {
    const { wrapper } = await mountWithPlugins(DeskBuddy, { props: { text: '' } })

    await wrapper.setProps({ text: '하' })
    expect(wrapper.get('.buddy-bubble').text()).toBe('끄적끄적…')
    const first = drawing(wrapper)
    await vi.advanceTimersByTimeAsync(130)
    expect(drawing(wrapper)).not.toBe(first)

    await vi.advanceTimersByTimeAsync(700)
    const rested = drawing(wrapper)
    await vi.advanceTimersByTimeAsync(500)
    expect(drawing(wrapper)).toBe(rested)
    wrapper.unmount()
  })

  it('결과에 맞게 반응했다가 다시 선다', async () => {
    const { wrapper } = await mountWithPlugins(DeskBuddy, { props: { text: '꿈' } })

    wrapper.vm.celebrate('GOOD')
    await vi.advanceTimersByTimeAsync(0)
    expect(wrapper.get('[data-testid="buddy"]').attributes('data-pose')).toBe('cheer')
    expect(wrapper.get('.buddy-bubble').text()).toBe('야호! 길몽이다')

    await vi.advanceTimersByTimeAsync(1600)
    expect(wrapper.get('[data-testid="buddy"]').attributes('data-pose')).toBe('stand')
    wrapper.unmount()
  })

  it('적는 도중에 화면을 떠나도 타이머가 남지 않는다', async () => {
    const { wrapper } = await mountWithPlugins(DeskBuddy, { props: { text: '' } })
    await wrapper.setProps({ text: '하늘' })

    wrapper.unmount()

    expect(vi.getTimerCount()).toBe(0)
  })
})
