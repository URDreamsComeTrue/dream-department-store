import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useFireplaceStore } from '@/stores/fireplace'

describe('fireplace 스토어', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    window.localStorage.clear()
  })

  it('넘겨받은 꿈은 한 번만 꺼낼 수 있고 브라우저에 남지 않는다', () => {
    const fireplace = useFireplaceStore()

    fireplace.queueBurn('무서운 꿈')

    expect(window.localStorage).toHaveLength(0)
    expect(fireplace.takePendingBurn()).toBe('무서운 꿈')
    expect(fireplace.takePendingBurn()).toBe('')
  })
})
