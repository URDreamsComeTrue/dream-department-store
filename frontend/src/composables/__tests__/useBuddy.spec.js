import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { effectScope } from 'vue'
import { useBuddy } from '@/composables/useBuddy'

describe('useBuddy', () => {
  let scope
  let buddy

  beforeEach(() => {
    vi.useFakeTimers()
    scope = effectScope()
    buddy = scope.run(() => useBuddy())
  })

  afterEach(() => {
    scope.stop()
    vi.useRealTimers()
  })

  it('시간을 주면 포즈를 취했다가 다시 선다', () => {
    buddy.pose('wave', 900)
    expect(buddy.state.pose).toBe('wave')
    vi.advanceTimersByTime(900)
    expect(buddy.state.pose).toBe('stand')
  })

  it('앞 포즈의 되돌리기가 새 포즈를 지우지 않는다', () => {
    buddy.pose('wave', 500)
    vi.advanceTimersByTime(400)
    buddy.pose('cheer', 500)
    vi.advanceTimersByTime(200)
    expect(buddy.state.pose).toBe('cheer')
  })

  it('앞 말풍선의 지우기가 새 말풍선을 지우지 않는다', () => {
    buddy.say('첫 번째', 1000)
    vi.advanceTimersByTime(800)
    buddy.say('두 번째', 1000)
    vi.advanceTimersByTime(500)
    expect(buddy.state.bubble).toBe('두 번째')
    vi.advanceTimersByTime(500)
    expect(buddy.state.bubble).toBe('')
  })

  it('걸어가는 동안 발을 바꾸고 도착하면 선다', async () => {
    const arrived = vi.fn()
    buddy.place(0, 0)
    buddy.walkTo({ x: 100 }, 600).then(arrived)
    expect(buddy.state).toMatchObject({ x: 100, y: 0, moveMs: 600, walking: true })
    vi.advanceTimersByTime(170)
    expect(buddy.state.pose).toBe('step')
    await vi.advanceTimersByTimeAsync(430)
    expect(buddy.state).toMatchObject({ walking: false, pose: 'stand' })
    expect(arrived).toHaveBeenCalledOnce()
  })

  it('걷다가 다른 곳으로 가면 앞 걸음은 도착으로 치지 않는다', async () => {
    const first = vi.fn()
    const second = vi.fn()
    buddy.walkTo({ x: 100 }, 600).then(first)
    await vi.advanceTimersByTimeAsync(300)
    buddy.walkTo({ x: 200 }, 600).then(second)
    await vi.advanceTimersByTimeAsync(600)
    expect(first).not.toHaveBeenCalled()
    expect(second).toHaveBeenCalledOnce()
  })

  it('화면이 사라지면 남은 타이머가 없다', () => {
    buddy.walkTo({ x: 100 }, 600)
    buddy.say('안녕')
    buddy.react('hop')
    scope.stop()
    expect(vi.getTimerCount()).toBe(0)
  })
})
