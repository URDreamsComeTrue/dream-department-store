import { afterEach, describe, expect, it } from 'vitest'
import { defineComponent, h } from 'vue'
import { mountWithPlugins, settle } from '@/components/__tests__/testMount'
import { socialErrorMessage } from '@/api/socialAuth'
import { useSocialLoginResult } from '@/composables/useSocialLoginResult'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useToastStore } from '@/stores/toast'

/** composable을 setup에서 부르고 바로 실행하는 테스트용 컴포넌트 */
const Host = defineComponent({
  setup() {
    const show = useSocialLoginResult()
    show()
    return () => h('div')
  },
})

describe('useSocialLoginResult', () => {
  afterEach(() => {
    useToastStore().hide()
  })

  it('socialError로 돌아오면 로그인 창을 열고 이유를 알려 준 뒤 주소에서 지운다', async () => {
    const { wrapper, router } = await mountWithPlugins(Host, {
      path: '/?socialError=cancelled&x=1',
    })
    await settle()

    expect(useAuthDialogStore().isOpen).toBe(true)
    expect(useAuthDialogStore().mode).toBe('login')
    expect(useToastStore().message).toBe(socialErrorMessage('cancelled'))
    expect(router.currentRoute.value.query).toEqual({ x: '1' })
    wrapper.unmount()
  })

  it('socialError가 없으면 아무것도 하지 않는다', async () => {
    const { wrapper } = await mountWithPlugins(Host, { path: '/' })
    await settle()

    expect(useAuthDialogStore().isOpen).toBe(false)
    expect(useToastStore().message).toBe('')
    wrapper.unmount()
  })
})
