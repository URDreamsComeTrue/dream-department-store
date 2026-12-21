import { afterEach, describe, expect, it, vi } from 'vitest'
import { setTransport } from '@/api/client'
import { resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import { startSocialLogin } from '@/api/socialAuth'
import AuthDialog from '@/components/AuthDialog.vue'
import { SIGNUP_GIFT } from '@/constants/policy'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { mountWithPlugins, settle } from './testMount'

// 실제 페이지 이동 대신 어떤 제공자로 가려 했는지만 기록합니다.
vi.mock('@/api/socialAuth', async (importOriginal) => ({
  ...(await importOriginal()),
  startSocialLogin: vi.fn(),
}))

async function openDialog(mode) {
  const { wrapper } = await mountWithPlugins(AuthDialog)
  useAuthDialogStore().open(mode)
  await settle()
  return wrapper
}

describe('AuthDialog', () => {
  afterEach(() => {
    resetTransport()
    vi.mocked(startSocialLogin).mockClear()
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

  it('소셜 로그인 버튼을 누르면 그 제공자의 백엔드 로그인 주소로 이동한다', async () => {
    useTestServer()
    const wrapper = await openDialog('login')

    await wrapper.get('.social-logins .kakao').trigger('click')

    expect(startSocialLogin).toHaveBeenCalledWith('kakao')
    wrapper.unmount()
  })

  it('실제 서버처럼 인증번호 요청 응답에 본문이 없어도 메일 안내를 보여 준다', async () => {
    setTransport(async () => null)
    const wrapper = await openDialog('signup')

    await wrapper.get('input[name="email"]').setValue('new@mongsang.test')
    await wrapper.findAll('.auth-inline .pbtn')[0].trigger('click')
    await settle()

    expect(wrapper.get('[data-testid="signup-verify-status"]').text()).toBe(
      '인증번호를 메일로 보냈어요. 10분 안에 입력해 주세요.',
    )
    expect(wrapper.get('.auth-error').text()).toBe('')
    wrapper.unmount()
  })
})
