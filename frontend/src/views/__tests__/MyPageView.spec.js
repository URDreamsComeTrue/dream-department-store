import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { loginAs, resetTransport, TEST_NOW, useTestServer } from '@/api/mock/__tests__/testServer'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import { useSessionStore } from '@/stores/session'
import MyPageView from '@/views/MyPageView.vue'

async function flush() {
  await vi.advanceTimersByTimeAsync(0)
}

/** test_buyer로 로그인해 방울 하나를 데려오고 봉인까지 열어 둡니다. */
async function buyerWithOpenedDream(server, state) {
  await loginAs(server, 'test_buyer')
  const store = state().members.find((member) => member.loginId === 'sample_store')
  const bubble = state().bubbles.find(
    (item) => item.sellerId === store.id && item.status === 'ON_SALE',
  )
  const { purchaseId } = await server.handle('POST', `/bubbles/${bubble.id}/purchase`, { body: {} })
  await server.handle('POST', `/me/purchases/${purchaseId}/open`)
  return { purchaseId, bubble }
}

async function mountMyPage(path = '/my') {
  const mounted = await mountWithPlugins(MyPageView, { path })
  await useSessionStore().load()
  await flush()
  return mounted
}

describe('MyPageView', () => {
  beforeEach(() => {
    // 화면은 브라우저 시각으로 기운 만료(24시간)를 판단하므로 목업 서버와 같은 시각에 고정합니다.
    vi.useFakeTimers({ now: TEST_NOW })
    window.localStorage.clear()
  })

  afterEach(() => {
    vi.useRealTimers()
    resetTransport()
  })

  it('꿈을 적용하면 캐릭터에 기운이 나타나고, 놓아주면 별이 되어 후기를 보낼 수 있다', async () => {
    const { server, state } = useTestServer()
    const { bubble } = await buyerWithOpenedDream(server, state)
    const { wrapper } = await mountMyPage()

    await wrapper.get('.apply').trigger('click')
    await flush()
    expect(wrapper.get('[data-testid="profile-stage"]').classes()).toContain('aura')
    expect(wrapper.get('.aura-status').text()).toContain(`${bubble.tag}의 기운이 적용 중`)

    await wrapper.get('.release').trigger('click')
    await flush()
    expect(wrapper.text()).toContain('꿈이 별이 되었어요')
    expect(wrapper.get('#my-tab-sky').attributes('aria-selected')).toBe('true')
    expect(wrapper.get('[data-testid="profile-stage"]').classes()).not.toContain('aura')

    const session = useSessionStore()
    const before = session.me.balance
    await wrapper.get('.review-box .chip').trigger('click')
    await wrapper.get('.send-review').trigger('click')
    await flush()
    expect(session.me.balance).toBe(before + 10)
    expect(state().reviews).toHaveLength(1)
    wrapper.unmount()
  })

  it('봉인을 열지 않은 꿈을 적용하려 하면 읽기 창을 먼저 연다', async () => {
    const { server, state } = useTestServer()
    await buyerWithOpenedDream(server, state)
    state().purchases[0].openedAt = null
    const { wrapper } = await mountMyPage()

    await wrapper.get('.apply').trigger('click')
    await flush()

    expect(wrapper.text()).toContain('긁기 어려우면 바로 열기')
    expect(state().purchases[0].status).toBe('KEPT')
    wrapper.unmount()
  })

  it('보관함에서 보관 중인 꿈을 삭제한다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const content = '시험장 문이 하나씩 열리고 따뜻한 빛이 쏟아졌어요.'
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content },
    })
    await server.handle('POST', '/me/dreams', { body: { content, classificationToken } })
    const { wrapper } = await mountMyPage()

    expect(wrapper.findAll('.news-card')).toHaveLength(1)
    expect(wrapper.text()).not.toContain('수정')
    await wrapper.get('.news-card .delete').trigger('click')
    await wrapper.get('.news-card .delete-confirm').trigger('click')
    await flush()

    expect(state().dreams.some((dream) => dream.content === content)).toBe(false)
    expect(wrapper.findAll('.news-card')).toHaveLength(0)
    wrapper.unmount()
  })

  it('캐릭터 꾸미기를 고르면 서버에 저장한다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountMyPage('/my?tab=character')

    const crown = wrapper.findAll('.custom-options button').find((b) => b.text() === '별 왕관')
    await crown.trigger('click')
    await flush()

    const buyer = state().members.find((member) => member.loginId === 'test_buyer')
    expect(state().profiles[buyer.id].accessory).toBe('crown')
    expect(crown.attributes('aria-pressed')).toBe('true')
    wrapper.unmount()
  })

  it('처음 들어온 회원은 잠꾸러기이고, 고르는 목록에서도 맨 앞이다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountMyPage('/my?tab=character')

    const choices = wrapper.findAll('.avatar-choice')
    expect(choices.map((b) => b.text())).toEqual(['잠꾸러기', '여자 캐릭터', '남자 캐릭터'])
    expect(choices.map((b) => b.attributes('aria-pressed'))).toEqual(['true', 'false', 'false'])
    wrapper.unmount()
  })

  it('다른 캐릭터를 고르면 잠꾸러기 모자 색이 머리 색으로 남지 않는다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountMyPage('/my?tab=character')

    const girl = wrapper.findAll('.avatar-choice').find((b) => b.text() === '여자 캐릭터')
    await girl.trigger('click')
    await flush()

    const buyer = state().members.find((member) => member.loginId === 'test_buyer')
    expect(state().profiles[buyer.id]).toMatchObject({
      avatar: 'girl',
      hairColor: 'brown',
      outfit: 'pink',
    })
    wrapper.unmount()
  })

  it('잠꾸러기를 고르면 저장되고, 머리 모양 대신 모자와 잠옷을 고르게 한다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountMyPage('/my?tab=character')

    const girl = wrapper.findAll('.avatar-choice').find((b) => b.text() === '여자 캐릭터')
    await girl.trigger('click')
    await flush()
    const sleepy = wrapper.findAll('.avatar-choice').find((b) => b.text() === '잠꾸러기')
    await sleepy.trigger('click')
    await flush()

    const buyer = state().members.find((member) => member.loginId === 'test_buyer')
    expect(state().profiles[buyer.id]).toMatchObject({ avatar: 'sleepy', accessory: 'none' })
    const labels = wrapper.findAll('.custom-row b').map((b) => b.text())
    expect(labels).toEqual(['모자 색', '피부색', '눈 색', '잠옷', '단추', '소품'])
    wrapper.unmount()
  })

  it('비밀번호를 확인하고 동의하면 탈퇴하고 첫 화면으로 간다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper, router } = await mountMyPage('/my?tab=settings')
    const push = vi.spyOn(router, 'push').mockResolvedValue()

    await wrapper.get('.leave-btn').trigger('click')
    await flush()
    expect(wrapper.get('.leave-confirm').attributes('disabled')).toBeDefined()
    await wrapper.get('#leave-password').setValue('test1234')
    await wrapper.get('.leave-check input').setValue(true)
    await wrapper.get('.leave-confirm').trigger('click')
    await flush()

    expect(state().members.some((member) => member.loginId === 'test_buyer')).toBe(false)
    expect(useSessionStore().isLoggedIn).toBe(false)
    expect(push).toHaveBeenCalledWith({ name: 'home' })
    wrapper.unmount()
  })

  it('화면을 떠나면 남은 타이머가 없다', async () => {
    const { server, state } = useTestServer()
    await buyerWithOpenedDream(server, state)
    const { wrapper } = await mountMyPage()

    wrapper.unmount()
    await flush()

    expect(vi.getTimerCount()).toBe(0)
  })

  it('경매 중인 꿈은 시작가를 보여 주고, 입찰이 없으면 내릴 수 있다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const content = '황금 들판에서 꽃이 피고 따뜻한 빛이 쏟아졌어요.'
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content },
    })
    await server.handle('POST', '/auctions', { body: { content, classificationToken } })
    const { wrapper } = await mountMyPage()

    expect(wrapper.get('.my-filter').text()).toContain('경매 중 1')
    expect(wrapper.get('.news-card').text()).toContain('시작가')
    await wrapper.get('.cancel-auction').trigger('click')
    await flush()

    expect(state().dreams.find((item) => item.content === content).status).toBe('KEPT')
    expect(wrapper.get('.my-filter').text()).not.toContain('경매 중')
    wrapper.unmount()
  })
})
