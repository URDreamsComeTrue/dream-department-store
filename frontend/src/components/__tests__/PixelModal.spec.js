import { afterEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import PixelModal from '@/components/PixelModal.vue'

function mountModal(props) {
  return mount(PixelModal, {
    props: { open: true, ...props },
    slots: { default: '<p class="body">내용</p>' },
    global: { stubs: { teleport: true } },
  })
}

describe('PixelModal', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('Esc를 누르면 닫아 달라고 알린다', async () => {
    const wrapper = mountModal()

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }))

    expect(wrapper.emitted('close')).toHaveLength(1)
    wrapper.unmount()
  })

  it('busy 동안에는 닫기 버튼이 없고 Esc도 무시한다', () => {
    const wrapper = mountModal({ busy: true })

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }))

    expect(wrapper.find('.close').exists()).toBe(false)
    expect(wrapper.emitted('close')).toBeUndefined()
    wrapper.unmount()
  })

  it('화면이 사라지면 Esc 리스너를 뗀다', () => {
    const remove = vi.spyOn(document, 'removeEventListener')
    const wrapper = mountModal()

    wrapper.unmount()

    expect(remove).toHaveBeenCalledWith('keydown', expect.any(Function))
  })
})
