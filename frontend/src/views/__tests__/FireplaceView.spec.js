import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { setTransport } from '@/api/client'
import { resetTransport } from '@/api/mock/__tests__/testServer'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import { useFireplaceStore } from '@/stores/fireplace'
import FireplaceView from '@/views/FireplaceView.vue'

/** 말하고, 걷고, 던지는 시간. jsdom은 크기가 0이라 손으로 날아오는 단계는 건너뜁니다. */
const CARRY_MS = 1200
const FLIGHT_MS = 1050
const BURN_MS = 2300 + 150

describe('FireplaceView', () => {
  let request

  beforeEach(() => {
    vi.useFakeTimers()
    window.localStorage.clear()
    request = vi.fn()
    setTransport(request)
  })

  afterEach(() => {
    vi.useRealTimers()
    resetTransport()
  })

  async function mountFireplace(options = {}) {
    const { wrapper } = await mountWithPlugins(FireplaceView, { path: '/fire', ...options })
    await vi.advanceTimersByTimeAsync(0)
    return wrapper
  }

  async function write(wrapper, text) {
    await wrapper.get('#nightmare').setValue(text)
    await wrapper.get('.toss-btn').trigger('click')
  }

  it('쪽지를 던지면 캐릭터가 들고 가서 던지고, 다 타면 사라진다', async () => {
    const wrapper = await mountFireplace()

    await write(wrapper, '괴물에게 쫓기는 꿈')
    expect(wrapper.get('#nightmare').element.value).toBe('')
    expect(wrapper.get('.toss-btn').attributes('disabled')).toBeDefined()
    await vi.advanceTimersByTimeAsync(500)
    expect(wrapper.get('[data-testid="buddy"]').classes()).toContain('walking')

    await vi.advanceTimersByTimeAsync(CARRY_MS - 500)
    expect(wrapper.get('.flying-note').text()).toBe('괴물에게 쫓기는 꿈')
    await vi.advanceTimersByTimeAsync(FLIGHT_MS)
    expect(wrapper.get('.after-msg').text()).toMatch(/화르륵|불티/)

    await vi.advanceTimersByTimeAsync(BURN_MS)
    expect(wrapper.find('.flying-note').exists()).toBe(false)
    expect(wrapper.get('.after-msg').text()).toBe('이 꿈은 여기 두고, 다음 아침으로 가요.')
    expect(wrapper.get('.toss-btn').attributes('disabled')).toBeUndefined()
    wrapper.unmount()
  })

  it('쪽지 내용을 서버로 보내지도 브라우저에 남기지도 않는다', async () => {
    const wrapper = await mountFireplace()

    await write(wrapper, '아무도 몰랐으면 하는 꿈')
    await vi.advanceTimersByTimeAsync(CARRY_MS + FLIGHT_MS + BURN_MS)

    expect(request).not.toHaveBeenCalled()
    expect(window.localStorage).toHaveLength(0)
    wrapper.unmount()
  })

  it('1자만 적으면 던지지 않고 적은 글을 그대로 둔다', async () => {
    const wrapper = await mountFireplace()

    await write(wrapper, '꿈')
    await vi.advanceTimersByTimeAsync(CARRY_MS)

    expect(wrapper.find('.flying-note').exists()).toBe(false)
    expect(wrapper.get('#nightmare').element.value).toBe('꿈')
    wrapper.unmount()
  })

  it('오늘의 꿈에서 넘어온 꿈은 곧장 태운다', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    useFireplaceStore().queueBurn('불길한 꿈')

    const wrapper = await mountFireplace({ pinia })
    await vi.advanceTimersByTimeAsync(350 + CARRY_MS)

    expect(wrapper.get('.flying-note').text()).toBe('불길한 꿈')
    wrapper.unmount()
  })

  it('태우는 도중에 화면을 떠나도 타이머가 남지 않는다', async () => {
    const wrapper = await mountFireplace()
    await write(wrapper, '괴물에게 쫓기는 꿈')
    await vi.advanceTimersByTimeAsync(CARRY_MS + FLIGHT_MS + 500)

    wrapper.unmount()

    expect(vi.getTimerCount()).toBe(0)
  })
})
