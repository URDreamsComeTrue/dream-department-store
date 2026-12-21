import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useToastStore } from '@/stores/toast'

describe('toast 스토어', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('문구를 잠깐 보여 주고 사라진다', () => {
    const toast = useToastStore()

    toast.show('보관했어요')
    expect(toast.message).toBe('보관했어요')

    vi.advanceTimersByTime(2400)
    expect(toast.message).toBe('')
  })

  it('새 문구가 오면 이전 타이머를 지우고 다시 센다 (타이머가 쌓이지 않는다)', () => {
    const toast = useToastStore()

    toast.show('첫 번째')
    vi.advanceTimersByTime(2000)
    toast.show('두 번째')

    expect(vi.getTimerCount()).toBe(1)
    vi.advanceTimersByTime(2000)
    expect(toast.message).toBe('두 번째')
  })
})
