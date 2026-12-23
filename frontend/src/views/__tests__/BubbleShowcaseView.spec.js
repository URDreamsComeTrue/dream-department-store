import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { loginAs, resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import PixelSprite from '@/components/PixelSprite.vue'
import { GUIDE_NPCS } from '@/constants/guideNpcs'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import BubbleShowcaseView from '@/views/BubbleShowcaseView.vue'

const GOOD_DREAM = '시험장 문이 하나씩 열리고 따뜻한 빛이 쏟아졌어요.'

async function flush() {
  await vi.advanceTimersByTimeAsync(0)
}

function onSaleCount(state, tag) {
  return state.bubbles.filter(
    (bubble) => bubble.status === 'ON_SALE' && (!tag || bubble.tag === tag),
  ).length
}

describe('BubbleShowcaseView', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    window.localStorage.clear()
  })

  afterEach(() => {
    vi.useRealTimers()
    resetTransport()
  })

  it('데려갈 수 있는 방울을 보여 주고, 태그로 거른다', async () => {
    const { state } = useTestServer()
    const { wrapper, router } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await flush()

    expect(wrapper.findAll('.card')).toHaveLength(onSaleCount(state()))
    const tag = state().bubbles[0].tag
    await wrapper
      .findAll('.chip')
      .find((chip) => chip.text() === tag)
      .trigger('click')
    await flush()

    expect(wrapper.findAll('.card')).toHaveLength(onSaleCount(state(), tag))
    expect(router.currentRoute.value.query.tag).toBe(tag)
    wrapper.unmount()
  })

  it('주소의 tag로 처음 거르기를 정한다', async () => {
    const { state } = useTestServer()
    const tag = state().bubbles[0].tag
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, {
      path: `/shop?tag=${encodeURIComponent(tag)}`,
    })
    await flush()

    expect(wrapper.get('.chip[aria-pressed="true"]').text()).toBe(tag)
    wrapper.unmount()
  })

  it('비로그인으로 데려가려 하면 로그인 창을 연다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await flush()

    await wrapper.get('.take-btn').trigger('click')

    expect(useAuthDialogStore().isOpen).toBe(true)
    wrapper.unmount()
  })

  it('꿈값을 치르면 잔액이 줄고, 배달 뒤 봉인이 보이며, 진열장에서 빠진다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    const session = useSessionStore()
    await session.load()
    await flush()
    const before = wrapper.findAll('.card').length

    await wrapper.get('.take-btn').trigger('click')
    await flush()
    await wrapper.get('#buyer-note').setValue('다음 주 면접')
    await wrapper.get('.pay-btn').trigger('click')
    await flush()

    // 별빛이 지갑에서 방울로 날아가는 동안에는 확인 화면에 머물고 잔액도 아직 그대로다.
    expect(wrapper.findAll('.fly-star')).toHaveLength(5)
    expect(wrapper.get('.pay-btn').text()).toBe('꿈값을 건네는 중...')
    expect(session.me.balance).toBe(500)
    await vi.advanceTimersByTimeAsync(1300)
    await flush()

    expect(session.me.balance).toBe(470)
    expect(wrapper.get('.pour-title').text()).toContain('배달')
    await vi.advanceTimersByTimeAsync(2100)
    expect(wrapper.text()).toContain('긁기 어려우면 바로 열기')
    expect(state().purchases).toHaveLength(1)
    // 방금 데려온 방울은 창을 닫을 때까지 카드에 남아 있다.
    expect(wrapper.findAll('.card')).toHaveLength(before)
    await wrapper.get('[aria-label="닫기"]').trigger('click')
    await flush()
    expect(wrapper.findAll('.card')).toHaveLength(before - 1)
    expect(wrapper.get('.shelf-mine').text()).toContain('데려온 방울 1개')
    wrapper.unmount()
  })

  it.each(Object.entries(GUIDE_NPCS))(
    '배달 화면에는 내가 고른 안내 NPC가 나온다 (%s)',
    async (guideNpc, npc) => {
      const { server } = useTestServer()
      await loginAs(server, 'test_buyer')
      await server.handle('PUT', '/me/profile', { body: { guideNpc } })
      const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
      await useSessionStore().load()
      await flush()

      await wrapper.get('.take-btn').trigger('click')
      await flush()
      await wrapper.get('.pay-btn').trigger('click')
      await flush()
      await vi.advanceTimersByTimeAsync(1300)
      await flush()

      expect(wrapper.get('.pour-title').text()).toBe(`${npc.name}가 방울을 배달하고 있어요`)
      expect(wrapper.get('.courier').getComponent(PixelSprite).props('rows')).toEqual(npc.rows)
      await vi.advanceTimersByTimeAsync(2100)
      wrapper.unmount()
    },
  )

  it('결제 버튼을 두 번 눌러도 한 번만 결제한다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await useSessionStore().load()
    await flush()

    await wrapper.get('.take-btn').trigger('click')
    await flush()
    const pay = wrapper.get('.pay-btn')
    await pay.trigger('click')
    await pay.trigger('click')
    await flush()

    expect(state().purchases).toHaveLength(1)
    await vi.advanceTimersByTimeAsync(2100)
    wrapper.unmount()
  })

  it('내 꿈 맡기기는 보관함의 길몽을 고르게 하고, 봉인하면 진열장에 올린다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })
    await server.handle('POST', '/me/dreams', {
      body: { content: GOOD_DREAM, classificationToken },
    })
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await useSessionStore().load()
    await flush()

    await wrapper.get('.sell-btn').trigger('click')
    await flush()
    const items = wrapper.findAll('.pick-item')
    expect(items).toHaveLength(1)
    await items[0].trigger('click')
    await flush()
    await wrapper.get('#seller-note').setValue('좋은 기운이 되길')
    await wrapper.get('.seal-btn').trigger('click')
    await flush()

    const dream = state().dreams.find((item) => item.content === GOOD_DREAM)
    expect(dream.status).toBe('SEALED')
    expect(wrapper.get('.card.mine .take-btn').text()).toBe('진열 중')
    wrapper.unmount()
  })

  it('다른 기운으로 거르던 중에 진열하면 전체로 되돌려 내 방울을 보여 준다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })
    const dream = await server.handle('POST', '/me/dreams', {
      body: { content: GOOD_DREAM, classificationToken },
    })
    const otherTag = dream.tag === '풍요' ? '건강' : '풍요'
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, {
      path: `/shop?tag=${encodeURIComponent(otherTag)}`,
    })
    await useSessionStore().load()
    await flush()

    await wrapper.get('.sell-btn').trigger('click')
    await flush()
    await wrapper.get('.pick-item').trigger('click')
    await wrapper.get('.seal-btn').trigger('click')
    await flush()

    expect(wrapper.get('.chip[aria-pressed="true"]').text()).toBe('전체')
    expect(wrapper.find('.card.mine').exists()).toBe(true)
    wrapper.unmount()
  })

  it('내가 진열한 방울도 함께 보여 주되 버튼이 잠겨 데려갈 수 없다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_seller')
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await useSessionStore().load()
    await flush()

    expect(wrapper.findAll('.card')).toHaveLength(onSaleCount(state()))
    const mine = wrapper.findAll('.card.mine')
    expect(mine).toHaveLength(1)
    const button = mine[0].get('.take-btn')
    expect(button.text()).toBe('진열 중')
    expect(button.attributes('disabled')).toBeDefined()
    expect(wrapper.get('.card:not(.mine) .take-btn').text()).toBe('이 방울 데려가기')
    wrapper.unmount()
  })

  it('오늘의 꿈에서 진열하고 넘어오면 그 방울이 보이게 스크롤하고 주소에서 표시를 지운다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_seller')
    const seller = state().members.find((member) => member.loginId === 'test_seller')
    const { id } = state().bubbles.find((bubble) => bubble.sellerId === seller.id)
    // jsdom에는 scrollIntoView가 없어서 어느 카드로 스크롤했는지 기록하는 함수를 넣어 준다.
    const scrolled = []
    Element.prototype.scrollIntoView = function scrollIntoView() {
      scrolled.push(this.dataset.bubbleId)
    }
    const { wrapper, router } = await mountWithPlugins(BubbleShowcaseView, {
      path: `/shop?listed=${id}`,
    })
    await useSessionStore().load()
    await flush()

    expect(scrolled).toEqual([String(id)])
    expect(router.currentRoute.value.query.listed).toBeUndefined()
    delete Element.prototype.scrollIntoView
    wrapper.unmount()
  })

  it('비로그인으로 고른 방울이 로그인해 보니 내 방울이면 데려오기 창을 열지 않는다', async () => {
    const { server, state } = useTestServer()
    const seller = state().members.find((member) => member.loginId === 'test_seller')
    const { id } = state().bubbles.find((bubble) => bubble.sellerId === seller.id)
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await flush()
    await wrapper.get(`[data-bubble-id="${id}"] .take-btn`).trigger('click')

    await loginAs(server, 'test_seller')
    await useSessionStore().load()
    await flush()

    expect(wrapper.find('#buyer-note').exists()).toBe(false)
    wrapper.unmount()
  })

  it('보고 있는 방울 앞으로 내 캐릭터가 가서 한마디 한다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await flush()

    await wrapper.findAll('.card')[1].trigger('mouseenter')
    expect(wrapper.get('[data-testid="buddy"]').classes()).toContain('walking')
    await vi.advanceTimersByTimeAsync(300)

    expect(wrapper.get('[data-testid="buddy"]').attributes('data-pose')).toBe('lookUp')
    expect(wrapper.get('.buddy-bubble').text()).toMatch(/꿈이다|느낌이야|예쁘다/)
    wrapper.unmount()
  })

  it('데려온 뒤 창을 닫으면 방울이 떠오르고, 캐릭터가 배웅한 다음 카드가 사라진다', async () => {
    // jsdom에는 크기가 없어서 화면에 보이는 방울처럼 크기를 정해 준다.
    const rect = { left: 40, top: 50, right: 140, bottom: 150, width: 100, height: 100 }
    vi.spyOn(Element.prototype, 'getBoundingClientRect').mockReturnValue(rect)
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await useSessionStore().load()
    await flush()
    const before = wrapper.findAll('.card').length
    await wrapper.get('.take-btn').trigger('click')
    await flush()
    await wrapper.get('.pay-btn').trigger('click')
    await vi.advanceTimersByTimeAsync(4000)

    await wrapper.get('[aria-label="닫기"]').trigger('click')
    await flush()
    expect(wrapper.find('.card.lifted').exists()).toBe(true)
    expect(wrapper.get('[data-testid="buddy"]').attributes('data-pose')).toBe('cheer')
    await vi.advanceTimersByTimeAsync(1520)
    expect(wrapper.find('.card.fading').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(420)
    expect(wrapper.findAll('.card')).toHaveLength(before - 1)
    wrapper.unmount()
    vi.restoreAllMocks()
  })

  it('화면을 떠나면 남은 타이머가 없다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountWithPlugins(BubbleShowcaseView, { path: '/shop' })
    await useSessionStore().load()
    await flush()
    await wrapper.get('.take-btn').trigger('click')
    await flush()
    await wrapper.get('.pay-btn').trigger('click')
    await flush()

    wrapper.unmount()
    await flush()

    expect(vi.getTimerCount()).toBe(0)
  })
})
