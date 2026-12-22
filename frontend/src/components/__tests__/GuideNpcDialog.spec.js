import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import GuideNpcDialog from '@/components/GuideNpcDialog.vue'
import { GUIDE_WELCOME_LINE, OCCASIONS } from '@/constants/occasions'
import { useSessionStore } from '@/stores/session'
import { mountWithPlugins } from './testMount'

// 타자기 효과는 35ms마다 한 글자, 끝나고 700ms 뒤에 다음 동작을 합니다.
const CHAR_MS = 35
const DONE_DELAY_MS = 700

function mountDialog() {
  return mountWithPlugins(GuideNpcDialog)
}

describe('GuideNpcDialog', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('처음 열리면 환영 대사를 한 글자씩 보여 준다', async () => {
    const { wrapper } = await mountDialog()

    await vi.advanceTimersByTimeAsync(CHAR_MS * GUIDE_WELCOME_LINE.length)

    expect(wrapper.get('[data-testid="guide-line"]').text()).toBe(GUIDE_WELCOME_LINE)
    wrapper.unmount()
  })

  it('상황 메뉴를 모두 보여 준다', async () => {
    const { wrapper } = await mountDialog()

    const labels = wrapper.findAll('.menu button').map((button) => button.text())

    expect(labels).toEqual(OCCASIONS.map((occasion) => occasion.label))
    wrapper.unmount()
  })

  it('상황을 고르면 선택 표시 후 대사가 끝나면 해당 태그로 방울 진열장에 간다', async () => {
    const { wrapper, router } = await mountDialog()
    // 실제 화면 이동(지연 로딩)까지 기다리지 않고, 어디로 이동하라고 했는지만 확인합니다.
    const push = vi.spyOn(router, 'push').mockResolvedValue()
    const occasion = OCCASIONS[0]

    const button = wrapper.findAll('.menu button')[0]
    await button.trigger('click')
    expect(button.attributes('aria-pressed')).toBe('true')

    await vi.advanceTimersByTimeAsync(CHAR_MS * occasion.line.length + DONE_DELAY_MS - 1)
    expect(push).not.toHaveBeenCalled()

    await vi.advanceTimersByTimeAsync(1)
    expect(push).toHaveBeenCalledExactlyOnceWith({
      name: 'bubble-showcase',
      query: { tag: occasion.tag },
    })
    wrapper.unmount()
  })

  it('로그인하면 자던 캐릭터가 일어나고, 그다음 아침 인사를 한다', async () => {
    const { wrapper } = await mountDialog()
    const session = useSessionStore()
    session.me = { id: 7, nickname: '꿈손님', profile: { avatar: 'girl' } }
    session.loaded = true
    await vi.advanceTimersByTimeAsync(0)
    expect(wrapper.get('.hero-buddy').classes()).toContain('sleeping')

    await vi.advanceTimersByTimeAsync(9500)

    expect(wrapper.get('[data-testid="guide-line"]').text()).toContain('꿈손님 님, 잘 주무셨어요?')
    wrapper.unmount()
  })

  it('화면을 떠나면 대사 타이머가 남지 않는다', async () => {
    const { wrapper } = await mountDialog()

    wrapper.unmount()

    expect(vi.getTimerCount()).toBe(0)
  })
})
