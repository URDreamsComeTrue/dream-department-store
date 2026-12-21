import { afterEach, describe, expect, it } from 'vitest'
import { resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import AuthDialog from '@/components/AuthDialog.vue'
import { SIGNUP_GIFT } from '@/constants/policy'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { mountWithPlugins, settle } from './testMount'

async function openDialog(mode) {
  const { wrapper } = await mountWithPlugins(AuthDialog)
  useAuthDialogStore().open(mode)
  await settle()
  return wrapper
}

describe('AuthDialog', () => {
  afterEach(() => {
    resetTransport()
    useToastStore().hide()
  })

  it('테스트 계정으로 로그인하면 창이 닫히고 세션에 회원이 들어온다', async () => {
    useTestServer()
    const wrapper = await openDialog('login')

    await wrapper.get('input[name="loginIdOrEmail"]').setValue('test_buyer')
    await wrapper.get('input[name="password"]').setValue('test1234')
    await wrapper.get('form').trigger('submit')
    await settle()

    expect(useSessionStore().me.nickname).toBe('꿈사는사람')
    expect(useAuthDialogStore().isOpen).toBe(false)
    wrapper.unmount()
  })

  it('비밀번호가 틀리면 창에 안내 문구를 보여 준다', async () => {
    useTestServer()
    const wrapper = await openDialog('login')

    await wrapper.get('input[name="loginIdOrEmail"]').setValue('test_buyer')
    await wrapper.get('input[name="password"]').setValue('nope-nope')
    await wrapper.get('form').trigger('submit')
    await settle()

    expect(wrapper.get('.auth-error').text()).toBe('아이디 또는 비밀번호를 확인해 주세요.')
    expect(useAuthDialogStore().isOpen).toBe(true)
    wrapper.unmount()
  })

  it('이메일 인증을 하지 않으면 가입 요청을 보내지 않는다', async () => {
    useTestServer()
    const wrapper = await openDialog('signup')

    await wrapper.get('input[name="nickname"]').setValue('새손님')
    await wrapper.get('input[name="loginId"]').setValue('new_member')
    await wrapper.get('input[name="password"]').setValue('password1')
    await wrapper.get('input[name="passwordAgain"]').setValue('password1')
    await wrapper.get('form').trigger('submit')

    expect(wrapper.get('.auth-error').text()).toBe('이메일 인증을 먼저 완료해 주세요.')
    expect(useSessionStore().isLoggedIn).toBe(false)
    wrapper.unmount()
  })

  it('인증번호를 받아 확인하고 가입하면 가입 선물이 든 채로 로그인된다', async () => {
    useTestServer()
    const wrapper = await openDialog('signup')

    await wrapper.get('input[name="nickname"]').setValue('새손님')
    await wrapper.get('input[name="loginId"]').setValue('New_Member')
    await wrapper.get('input[name="email"]').setValue('new@mongsang.test')
    const buttons = wrapper.findAll('.auth-inline .pbtn')
    await buttons[0].trigger('click')
    await settle()
    const code = /\d{6}/.exec(wrapper.get('[data-testid="signup-verify-status"]').text())[0]
    await wrapper.get('input[name="code"]').setValue(code)
    await buttons[1].trigger('click')
    await settle()
    await wrapper.get('input[name="password"]').setValue('password1')
    await wrapper.get('input[name="passwordAgain"]').setValue('password1')
    await wrapper.get('form').trigger('submit')
    await settle()

    const session = useSessionStore()
    expect(session.me.loginId).toBe('new_member')
    expect(session.me.balance).toBe(SIGNUP_GIFT)
    wrapper.unmount()
  })
})
