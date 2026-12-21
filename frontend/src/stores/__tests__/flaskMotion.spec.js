import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useFlaskMotionStore } from '@/stores/flaskMotion'

describe('flaskMotion 스토어', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('창을 닫기 전까지는 기다리고, 닫으면 차례대로 꺼낸다', () => {
    const motion = useFlaskMotionStore()
    motion.queue('인연')
    motion.queue('건강')

    expect(motion.heldCount).toBe(2)
    expect(motion.takeNext()).toBeUndefined()
    motion.release()
    expect(motion.takeNext()).toBe('인연')
    expect(motion.heldCount).toBe(1)
  })

  it('reset이면 남은 연출을 버린다', () => {
    const motion = useFlaskMotionStore()
    motion.queue('인연')
    motion.reset()
    expect(motion.heldCount).toBe(0)
  })
})
