import { afterEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { nextTick, reactive } from 'vue'
import BuddyCharacter from '@/components/BuddyCharacter.vue'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import { GUEST_DROP_PALETTE } from '@/constants/guestDrop'
import { useSessionStore } from '@/stores/session'

function buddyState(change = {}) {
  return reactive({
    pose: 'stand',
    x: null,
    y: null,
    moveMs: 0,
    walking: false,
    reaction: '',
    bubble: '',
    bubbleId: 0,
    carrying: false,
    ...change,
  })
}

const NOW = Date.parse('2026-12-23T12:00:00+09:00')
const HOUR_MS = 3600_000

function memberWithEffect(tag, leftMs) {
  const effect = { purchaseId: 1, tag, effectUntil: new Date(NOW + leftMs).toISOString() }
  return { id: 1, profile: { avatar: 'girl', effect } }
}

async function mountWithEffect(me, props = {}) {
  vi.useFakeTimers({ now: NOW })
  const pinia = createPinia()
  setActivePinia(pinia)
  const session = useSessionStore()
  session.me = me
  const { wrapper } = await mountWithPlugins(BuddyCharacter, {
    props: { buddy: buddyState(), scale: 4, ...props },
    pinia,
  })
  return { wrapper, session }
}

describe('BuddyCharacter', () => {
  afterEach(() => {
    vi.useRealTimers()
  })

  it('적용 중인 꿈 기운을 두르고, 다른 꿈으로 바꾸거나 놓아주면 바로 따라간다', async () => {
    const { wrapper, session } = await mountWithEffect(memberWithEffect('인연', HOUR_MS))
    expect(wrapper.get('[data-testid="buddy-aura"]').attributes('data-effect')).toBe('인연')
    expect(wrapper.get('.buddy-body').classes()).toContain('glowing')
    expect(wrapper.findAll('.aura-mark').map((mark) => mark.text())).toEqual(['♥', '♡', '♥', '♡'])

    session.me = memberWithEffect('건강', HOUR_MS)
    await nextTick()
    expect(wrapper.get('[data-testid="buddy-aura"]').attributes('data-effect')).toBe('건강')

    session.me = { id: 1, profile: { avatar: 'girl', effect: null } }
    await nextTick()
    expect(wrapper.find('[data-testid="buddy-aura"]').exists()).toBe(false)
    expect(wrapper.get('.buddy-body').classes()).not.toContain('glowing')
    wrapper.unmount()
  })

  it('화면을 켜 둔 채 시간이 끝나면 기운이 사라진다', async () => {
    const { wrapper } = await mountWithEffect(memberWithEffect('풍요', HOUR_MS))

    await vi.advanceTimersByTimeAsync(HOUR_MS - 1)
    expect(wrapper.find('[data-testid="buddy-aura"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(1)
    expect(wrapper.find('[data-testid="buddy-aura"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('기운이 남은 채 화면을 떠나도 타이머가 남지 않는다', async () => {
    const { wrapper } = await mountWithEffect(memberWithEffect('풍요', HOUR_MS))
    wrapper.unmount()
    expect(vi.getTimerCount()).toBe(0)
  })

  it('로그인 전에는 꿈방울이고, 로그인하면 꾸민 소품까지 나온다', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const { wrapper } = await mountWithPlugins(BuddyCharacter, {
      props: { buddy: buddyState(), scale: 4 },
      pinia,
    })
    expect(wrapper.classes()).toContain('guest')
    expect(wrapper.find('.buddy-accessory').exists()).toBe(false)

    useSessionStore().me = { id: 1, profile: { avatar: 'girl', accessory: 'bow' } }
    await nextTick()
    expect(wrapper.classes()).not.toContain('guest')
    expect(wrapper.find('.buddy-accessory').exists()).toBe(true)
    wrapper.unmount()
  })

  it('꿈방울은 가끔 눈을 깜빡이고, 화면을 떠나면 타이머가 남지 않는다', async () => {
    const { wrapper } = await mountWithEffect(null)
    const eyes = () => wrapper.findAll(`.buddy-sprite rect[fill="${GUEST_DROP_PALETTE.E}"]`).length
    expect(eyes()).toBeGreaterThan(0)

    await vi.advanceTimersByTimeAsync(3300)
    expect(eyes()).toBe(0)
    await vi.advanceTimersByTimeAsync(160)
    expect(eyes()).toBeGreaterThan(0)

    wrapper.unmount()
    expect(vi.getTimerCount()).toBe(0)
  })

  it('로그인했어도 asGuest면 꿈방울로 그린다', async () => {
    const { wrapper } = await mountWithEffect(
      { id: 1, profile: { avatar: 'girl' } },
      { asGuest: true },
    )
    expect(wrapper.classes()).toContain('guest')
    wrapper.unmount()
  })

  it('말풍선, 몸짓, 위치를 그대로 그린다', async () => {
    const buddy = buddyState({ bubble: '안녕', reaction: 'hop', x: 30, y: 12, moveMs: 500 })
    const { wrapper } = await mountWithPlugins(BuddyCharacter, { props: { buddy, scale: 4 } })
    expect(wrapper.get('.buddy-bubble').text()).toBe('안녕')
    expect(wrapper.classes()).toContain('hop')
    expect(wrapper.element.style.left).toBe('30px')
    expect(wrapper.element.style.transition).toContain('500ms')
    wrapper.unmount()
  })
})
