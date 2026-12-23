import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import HeroBuddy from '@/components/HeroBuddy.vue'
import { useSessionStore } from '@/stores/session'

const MEMBER = { id: 7, nickname: '꿈손님', profile: { avatar: 'girl' } }
const WHOLE_SCENE_MS = 6800

async function mountHero(me, pinia = createPinia()) {
  setActivePinia(pinia)
  const session = useSessionStore()
  session.me = me
  session.loaded = true
  const { wrapper } = await mountWithPlugins(HeroBuddy, { pinia })
  await vi.advanceTimersByTimeAsync(0)
  return { wrapper, session, pinia }
}

function phaseOf(wrapper) {
  return wrapper.get('.hero-buddy').classes()
}

describe('HeroBuddy', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('꿈을 적용 중이어도 첫 화면의 캐릭터에는 기운이 나오지 않는다', async () => {
    const effect = {
      purchaseId: 1,
      tag: '인연',
      effectUntil: new Date(Date.now() + 3600_000).toISOString(),
    }
    const profile = { ...MEMBER.profile, effect }
    const { wrapper } = await mountHero({ ...MEMBER, profile })

    expect(wrapper.find('.hero-buddy').exists()).toBe(true)
    expect(wrapper.find('[data-testid="buddy-aura"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('로그인 전에는 침대 없이 꿈방울만 서 있다', async () => {
    const { wrapper } = await mountHero(null)

    expect(wrapper.find('[data-testid="hero-bed"]').exists()).toBe(false)
    expect(phaseOf(wrapper)).toEqual(expect.arrayContaining(['guest', 'awake']))
    await wrapper.get('.hero-buddy').trigger('click')
    expect(wrapper.get('.buddy-bubble').text()).toContain('로그인하면')
    wrapper.unmount()
  })

  it('꿈방울 셋이 차례로 떠오르고 터지면, 일어나 기지개를 켜고 걸어간다', async () => {
    const { wrapper } = await mountHero(MEMBER)

    expect(phaseOf(wrapper)).toContain('sleeping')
    await vi.advanceTimersByTimeAsync(2100)
    expect(wrapper.findAll('.dream-bubble')).toHaveLength(3)
    await vi.advanceTimersByTimeAsync(950)
    expect(wrapper.findAll('.dream-bubble')).toHaveLength(0)
    await vi.advanceTimersByTimeAsync(700)
    expect(phaseOf(wrapper)).toContain('sitting')
    await vi.advanceTimersByTimeAsync(600)
    expect(wrapper.get('.buddy-bubble').text()).toBe('으라차~')
    expect(wrapper.emitted('awake')).toBeUndefined()
    await vi.advanceTimersByTimeAsync(2500)
    expect(phaseOf(wrapper)).toContain('awake')
    expect(wrapper.emitted('awake')).toHaveLength(1)
    wrapper.unmount()
  })

  it('다른 화면에 갔다 오면 다시 자지 않는다', async () => {
    const { wrapper, pinia } = await mountHero(MEMBER)
    await vi.advanceTimersByTimeAsync(WHOLE_SCENE_MS)
    wrapper.unmount()

    const again = await mountHero(MEMBER, pinia)

    expect(phaseOf(again.wrapper)).toContain('awake')
    again.wrapper.unmount()
  })

  it('자는 도중에 로그아웃하면 장면을 멈추고 꿈방울로 선다', async () => {
    const { wrapper, session } = await mountHero(MEMBER)
    await vi.advanceTimersByTimeAsync(1000)

    session.me = null
    await vi.advanceTimersByTimeAsync(WHOLE_SCENE_MS)

    expect(phaseOf(wrapper)).toEqual(expect.arrayContaining(['guest', 'awake']))
    expect(wrapper.emitted('awake')).toBeUndefined()
    wrapper.unmount()
  })

  it('첫 화면에서 로그인하면 꿈방울이 터진 뒤 침대에서 깨어난다', async () => {
    const { wrapper, session } = await mountHero(null)

    session.me = MEMBER
    await vi.advanceTimersByTimeAsync(600)
    expect(phaseOf(wrapper)).toEqual(expect.arrayContaining(['guest', 'guest-popping']))
    expect(wrapper.find('[data-testid="hero-bed"]').exists()).toBe(false)

    await vi.advanceTimersByTimeAsync(700)
    expect(phaseOf(wrapper)).toContain('guest-popped')
    expect(wrapper.findAll('.dream-drop').length).toBeGreaterThan(0)

    await vi.advanceTimersByTimeAsync(600)
    expect(phaseOf(wrapper)).toContain('sleeping')
    expect(phaseOf(wrapper)).not.toContain('guest')
    expect(wrapper.find('[data-testid="hero-bed"]').exists()).toBe(true)

    await vi.advanceTimersByTimeAsync(WHOLE_SCENE_MS)
    expect(wrapper.emitted('awake')).toHaveLength(1)
    wrapper.unmount()
  })

  it('꿈방울이 터지는 도중에 로그아웃하면 다시 꿈방울로 선다', async () => {
    const { wrapper, session } = await mountHero(null)
    session.me = MEMBER
    await vi.advanceTimersByTimeAsync(1300)

    session.me = null
    await vi.advanceTimersByTimeAsync(WHOLE_SCENE_MS)

    expect(phaseOf(wrapper)).toEqual(expect.arrayContaining(['guest', 'awake']))
    expect(wrapper.findAll('.dream-drop')).toHaveLength(0)
    expect(wrapper.emitted('awake')).toBeUndefined()
    wrapper.unmount()
  })

  it('장면 도중에 화면을 떠나도 타이머가 남지 않는다', async () => {
    const { wrapper } = await mountHero(MEMBER)
    await vi.advanceTimersByTimeAsync(5800)

    wrapper.unmount()

    expect(vi.getTimerCount()).toBe(0)
  })
})
