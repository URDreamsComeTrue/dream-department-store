import { afterEach, describe, expect, it } from 'vitest'
import { loginAs, resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import App from '@/App.vue'
import { mountWithPlugins, settle } from '@/components/__tests__/testMount'

describe('App', () => {
  afterEach(resetTransport)

  it('비로그인으로 마이페이지에 들어오면 잠금 화면을 보여 준다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(App, { path: '/my' })
    await settle()

    expect(wrapper.text()).toContain('로그인 후 이용할 수 있어요')
    wrapper.unmount()
  })

  it('로그인한 상태면 잠금 화면 없이 화면을 연다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountWithPlugins(App, { path: '/my' })
    await settle()

    expect(wrapper.text()).not.toContain('로그인 후 이용할 수 있어요')
    wrapper.unmount()
  })
})
