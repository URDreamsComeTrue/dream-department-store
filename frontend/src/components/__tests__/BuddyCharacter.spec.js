import { describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { nextTick, reactive } from 'vue'
import BuddyCharacter from '@/components/BuddyCharacter.vue'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import { useSessionStore } from '@/stores/session'

function buddyState(change = {}) {
  return reactive({
    pose: 'stand',
    x: null,
    y: null,
    moveMs: 0,
    walking: false,
    reaction: '',
    bubble: '',
    bubbleId: 0,
    carrying: false,
    ...change,
  })
}

describe('BuddyCharacter', () => {
  it('로그인 전에는 실루엣이고, 로그인하면 꾸민 소품까지 나온다', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const { wrapper } = await mountWithPlugins(BuddyCharacter, {
      props: { buddy: buddyState(), scale: 4 },
      pinia,
    })
    expect(wrapper.classes()).toContain('guest')
    expect(wrapper.find('.buddy-accessory').exists()).toBe(false)

    useSessionStore().me = { id: 1, profile: { avatar: 'girl', accessory: 'bow' } }
    await nextTick()
    expect(wrapper.classes()).not.toContain('guest')
    expect(wrapper.find('.buddy-accessory').exists()).toBe(true)
    wrapper.unmount()
  })

  it('말풍선, 몸짓, 위치를 그대로 그린다', async () => {
    const buddy = buddyState({ bubble: '안녕', reaction: 'hop', x: 30, y: 12, moveMs: 500 })
    const { wrapper } = await mountWithPlugins(BuddyCharacter, { props: { buddy, scale: 4 } })
    expect(wrapper.get('.buddy-bubble').text()).toBe('안녕')
    expect(wrapper.classes()).toContain('hop')
    expect(wrapper.element.style.left).toBe('30px')
    expect(wrapper.element.style.transition).toContain('500ms')
    wrapper.unmount()
  })
})
