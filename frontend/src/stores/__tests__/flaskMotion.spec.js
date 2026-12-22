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
    expect(motion.takeNext()).toEqual({ tag: '인연', origin: null })
    expect(motion.heldCount).toBe(1)
  })

  it('출발할 자리를 주면 방울과 함께 넘긴다', () => {
    const motion = useFlaskMotionStore()
    motion.queue('인연')
    motion.release({ left: 10, top: 20 })
    // 창이 닫히며 한 번 더 불려도 자리는 그대로다.
    motion.release()
    expect(motion.takeNext()).toEqual({ tag: '인연', origin: { left: 10, top: 20 } })
  })

  it('reset이면 남은 연출을 버린다', () => {
    const motion = useFlaskMotionStore()
    motion.queue('인연')
    motion.reset()
    expect(motion.heldCount).toBe(0)
  })
})
