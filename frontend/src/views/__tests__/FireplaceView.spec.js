import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import { useFireplaceStore } from '@/stores/fireplace'
import FireplaceView from '@/views/FireplaceView.vue'

async function flush() {
  await vi.advanceTimersByTimeAsync(0)
}

describe('FireplaceView', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    window.localStorage.clear()
  })

  afterEach(() => {
    vi.useRealTimers()
    resetTransport()
    window.localStorage.clear()
  })

  it('쪽지를 접으면 목록에 올라오고, 불에 던지면 타는 연출 뒤 사라진다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(FireplaceView, { path: '/fire' })
    await flush()

    await wrapper.get('#nightmare').setValue('괴물에게 쫓기는 꿈')
    await wrapper.get('.nightmare-workspace .btns .pbtn').trigger('click')
    await flush()
    expect(wrapper.findAll('.nightmare-card p').map((p) => p.text())).toEqual([
      '괴물에게 쫓기는 꿈',
    ])

    await wrapper.get('.nightmare-card .pbtn').trigger('click')
    await flush()
    expect(wrapper.get('.after-msg').text()).toContain('날아가고')

    await vi.advanceTimersByTimeAsync(1050)
    expect(wrapper.get('.after-msg').text()).toContain('화르륵')

    await vi.advanceTimersByTimeAsync(850)
    expect(wrapper.find('.nightmare-card').exists()).toBe(false)
    expect(wrapper.get('.after-msg').text()).toBe('이 꿈은 여기 두고, 다음 아침으로 가요.')
    wrapper.unmount()
  })

  it('1자만 적으면 접지 않는다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(FireplaceView, { path: '/fire' })
    await flush()

    await wrapper.get('#nightmare').setValue('꿈')
    await wrapper.get('.nightmare-workspace .btns .pbtn').trigger('click')
    await flush()

    expect(wrapper.find('.nightmare-card').exists()).toBe(false)
    wrapper.unmount()
  })

  it('오늘의 꿈에서 바로 태우기로 오면 저장 없이 곧장 태운다', async () => {
    const { state } = useTestServer()
    const pinia = createPinia()
    setActivePinia(pinia)
    useFireplaceStore().queueBurn('불길한 꿈')

    const { wrapper } = await mountWithPlugins(FireplaceView, { path: '/fire', pinia })
    await flush()
    expect(wrapper.get('.nightmare-card p').text()).toBe('불길한 꿈')

    await vi.advanceTimersByTimeAsync(200 + 1050 + 850)
    expect(wrapper.find('.nightmare-card').exists()).toBe(false)
    expect(state().notes).toHaveLength(0)
    wrapper.unmount()
  })

  it('화면을 떠나면 불꽃 타이머와 연출 타이머가 남지 않는다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(FireplaceView, { path: '/fire' })
    await flush()

    wrapper.unmount()

    expect(vi.getTimerCount()).toBe(0)
  })
})
