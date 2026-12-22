import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import HeaderFlask from '@/components/HeaderFlask.vue'
import { useFlaskMotionStore } from '@/stores/flaskMotion'
import { useSessionStore } from '@/stores/session'

async function mountWithMember(flask) {
  const mounted = await mountWithPlugins(HeaderFlask)
  useSessionStore().me = { id: 7, nickname: '꿈손님', balance: 0, flask }
  await vi.advanceTimersByTimeAsync(0)
  return mounted
}

function shownCount(wrapper) {
  return wrapper.get('[data-testid="mini-flask"]').attributes('aria-label')
}

describe('HeaderFlask', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('로그인한 뒤 처음 보이면 빈 병부터 차오른다', async () => {
    const { wrapper } = await mountWithMember(['인연', '건강'])

    const liquid = wrapper.get('[data-testid="flask-liquid"]')
    expect(liquid.attributes('style')).toContain('--from: 100.0%')
    wrapper.unmount()
  })

  it('창을 닫으면 방울이 날아와 한 칸 차오르고 +1 방울이 잠깐 보인다', async () => {
    const { wrapper } = await mountWithMember(['인연'])
    const motion = useFlaskMotionStore()
    const session = useSessionStore()

    motion.queue('건강')
    session.me = { ...session.me, flask: ['인연', '건강'] }
    await vi.advanceTimersByTimeAsync(0)
    expect(wrapper.get('svg').attributes('aria-label')).toBe('꿈병, 1방울')

    motion.release()
    await vi.advanceTimersByTimeAsync(0)
    expect(wrapper.find('.fly-drop').exists()).toBe(true)

    await vi.advanceTimersByTimeAsync(820)
    expect(wrapper.find('.fly-drop').exists()).toBe(false)
    expect(wrapper.get('svg').attributes('aria-label')).toBe('꿈병, 2방울')
    expect(wrapper.find('[data-testid="flask-plus"]').exists()).toBe(true)

    await vi.advanceTimersByTimeAsync(1700)
    expect(wrapper.find('[data-testid="flask-plus"]').exists()).toBe(false)
    expect(shownCount(wrapper)).toBe('내 꿈병 2방울, 마이페이지로 이동')
    wrapper.unmount()
  })

  it('진열장 카드에서 출발하면 먼저 떠오른 뒤에 날아간다', async () => {
    const { wrapper } = await mountWithMember(['인연'])
    const motion = useFlaskMotionStore()
    motion.queue('건강')
    motion.release({ left: 120, top: 300 })
    await vi.advanceTimersByTimeAsync(0)

    const drop = wrapper.get('.fly-drop')
    expect(drop.classes()).toContain('lifting')
    expect(drop.attributes('style')).toContain('left: 120px')
    await vi.advanceTimersByTimeAsync(740)
    expect(drop.classes()).not.toContain('lifting')
    await vi.advanceTimersByTimeAsync(820)
    expect(wrapper.find('.fly-drop').exists()).toBe(false)
    wrapper.unmount()
  })

  it('연출 중에 헤더가 사라지면 타이머가 남지 않는다', async () => {
    const { wrapper } = await mountWithMember(['인연'])
    const motion = useFlaskMotionStore()
    motion.queue('건강')
    motion.release()
    await vi.advanceTimersByTimeAsync(100)

    wrapper.unmount()

    expect(vi.getTimerCount()).toBe(0)
  })
})
