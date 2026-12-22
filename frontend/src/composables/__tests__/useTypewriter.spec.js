import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { effectScope } from 'vue'
import { useTypewriter } from '@/composables/useTypewriter'

describe('useTypewriter', () => {
  let scope

  beforeEach(() => {
    vi.useFakeTimers()
    scope = effectScope()
  })

  afterEach(() => {
    scope.stop()
    vi.useRealTimers()
  })

  it('대사를 한 글자씩 보여 주고 끝나면 onDone을 부른다', () => {
    const onDone = vi.fn()
    const typewriter = scope.run(() => useTypewriter({ charMs: 10, doneDelayMs: 100 }))

    typewriter.say('안녕', onDone)
    vi.advanceTimersByTime(10)
    expect(typewriter.text.value).toBe('안')
    expect(typewriter.isTyping.value).toBe(true)

    vi.advanceTimersByTime(10)
    expect(typewriter.text.value).toBe('안녕')
    expect(typewriter.isTyping.value).toBe(false)
    expect(onDone).not.toHaveBeenCalled()

    vi.advanceTimersByTime(100)
    expect(onDone).toHaveBeenCalledOnce()
  })

  it('말하는 도중 새 대사를 시작하면 이전 대사와 onDone은 취소된다', () => {
    const firstDone = vi.fn()
    const typewriter = scope.run(() => useTypewriter({ charMs: 10, doneDelayMs: 100 }))

    typewriter.say('첫 번째 대사', firstDone)
    vi.advanceTimersByTime(20)
    typewriter.say('둘')
    vi.advanceTimersByTime(1000)

    expect(typewriter.text.value).toBe('둘')
    expect(firstDone).not.toHaveBeenCalled()
  })

  it('scope가 끝나면 남은 타이머를 모두 정리한다', () => {
    const onDone = vi.fn()
    const typewriter = scope.run(() => useTypewriter({ charMs: 10, doneDelayMs: 100 }))

    typewriter.say('긴 대사입니다', onDone)
    scope.stop()

    expect(vi.getTimerCount()).toBe(0)
    vi.advanceTimersByTime(1000)
    expect(onDone).not.toHaveBeenCalled()
  })
})
