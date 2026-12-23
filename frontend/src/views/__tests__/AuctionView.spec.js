import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { loginAs, resetTransport, TEST_NOW, useTestServer } from '@/api/mock/__tests__/testServer'
import { setTransport } from '@/api/client'
import { mountWithPlugins } from '@/components/__tests__/testMount'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import AuctionView from '@/views/AuctionView.vue'

const REFRESH_MS = 10_000
const HOUR = 3600_000

async function flush() {
  await vi.advanceTimersByTimeAsync(0)
}

async function mountHall({ loginId } = {}) {
  const test = useTestServer()
  if (loginId) await loginAs(test.server, loginId)
  const { wrapper } = await mountWithPlugins(AuctionView, { path: '/special' })
  const session = useSessionStore()
  if (loginId) await session.load()
  await flush()
  return { ...test, wrapper, session }
}

/** 화면을 거치지 않고 다른 회원이 입찰한 상태를 만듭니다. */
function outbid(state, auctionId, amount) {
  const auction = state.auctions.find((item) => item.id === auctionId)
  state.wallets[auction.highestBidderId] += auction.highestBid
  auction.highestBidderId = state.members.find((item) => item.loginId === 'sample_bidder').id
  auction.highestBid = amount
  auction.bidCount += 1
}

describe('AuctionView', () => {
  beforeEach(() => {
    vi.useFakeTimers({ now: TEST_NOW })
    window.localStorage.clear()
  })

  afterEach(() => {
    vi.useRealTimers()
    resetTransport()
  })

  it('진행 중인 경매를 마감이 가까운 순으로 보여 준다', async () => {
    const { wrapper } = await mountHall()

    const cards = wrapper.findAll('.auction-card')
    expect(cards).toHaveLength(4)
    expect(cards[0].text()).toContain('5시간')
    expect(cards[0].text()).toContain('4성급')
    expect(cards[0].get('input').element.value).toBe('250')
    wrapper.unmount()
  })

  it('비로그인으로 입찰하면 로그인 창만 열고 입찰하지 않는다', async () => {
    const { wrapper, state } = await mountHall()

    await wrapper.get('.bid-form').trigger('submit')
    await flush()

    expect(useAuthDialogStore().isOpen).toBe(true)
    expect(state().auctions[0].bidCount).toBe(3)
    wrapper.unmount()
  })

  it('입찰하면 잔액이 줄고 최고 입찰자로 보인다. 두 번 눌러도 한 번만 입찰한다', async () => {
    const { wrapper, session, state } = await mountHall({ loginId: 'test_buyer' })

    const form = wrapper.get('.bid-form')
    form.trigger('submit')
    form.trigger('submit')
    await flush()

    expect(session.me.balance).toBe(250)
    expect(state().auctions[0].bidCount).toBe(4)
    expect(wrapper.get('.leading').text()).toContain('최고 입찰자')
    wrapper.unmount()
  })

  it('보유 별빛보다 많거나 최소 금액보다 적으면 입찰 버튼을 막는다', async () => {
    const { wrapper } = await mountHall({ loginId: 'test_buyer' })
    const input = wrapper.get('.bid-form input')

    await input.setValue('501')
    expect(wrapper.get('.bid-btn').attributes('disabled')).toBeDefined()
    expect(wrapper.get('.bid-preview').text()).toContain('보유 별빛보다 많아요')
    await input.setValue('249')
    expect(wrapper.get('.bid-btn').attributes('disabled')).toBeDefined()
    await input.setValue('250')
    expect(wrapper.get('.bid-btn').attributes('disabled')).toBeUndefined()
    wrapper.unmount()
  })

  it('다른 분이 더 높게 입찰하면 알려 주고 돌려받은 잔액으로 바꾼다', async () => {
    const { wrapper, session, state } = await mountHall({ loginId: 'test_buyer' })
    await wrapper.get('.bid-form').trigger('submit')
    await flush()
    outbid(state(), state().auctions[0].id, 300)

    await vi.advanceTimersByTimeAsync(REFRESH_MS)
    await flush()

    expect(session.me.balance).toBe(500)
    expect(useToastStore().message).toContain('더 높게 입찰했어요')
    expect(wrapper.get('.bid-form input').element.value).toBe('310')
    wrapper.unmount()
  })

  it('직접 적은 금액은 현재가가 올라도 바꾸지 않는다', async () => {
    const { wrapper, state } = await mountHall({ loginId: 'test_buyer' })
    await wrapper.get('.bid-form input').setValue('255')
    outbid(state(), state().auctions[0].id, 300)

    await vi.advanceTimersByTimeAsync(REFRESH_MS)
    await flush()

    expect(wrapper.get('.bid-form input').element.value).toBe('255')
    expect(wrapper.get('.bid-btn').attributes('disabled')).toBeDefined()
    wrapper.unmount()
  })

  it('낙찰되면 알려 주고, 마감 필터에서 결과와 마이페이지 링크가 보인다', async () => {
    const { wrapper, clock } = await mountHall({ loginId: 'test_buyer' })
    await wrapper.get('.bid-form').trigger('submit')
    await flush()
    clock.now += 6 * HOUR

    await vi.advanceTimersByTimeAsync(REFRESH_MS)
    await flush()

    expect(wrapper.findAll('.auction-card')).toHaveLength(3)
    expect(useToastStore().message).toContain('낙찰받았어요')
    await wrapper.get('.filter-toggle').trigger('click')
    await wrapper.get('.status-buttons button:nth-child(2)').trigger('click')

    const card = wrapper.get('.auction-card.is-ended')
    expect(wrapper.findAll('.auction-card')).toHaveLength(1)
    expect(card.text()).toContain('최종가 250 별빛')
    expect(card.text()).toContain('내가 250 별빛에 낙찰받았어요')
    expect(card.find('.bid-form').exists()).toBe(false)
    expect(card.get('a').attributes('href')).toBe('/my')
    wrapper.unmount()
  })

  it('입찰 전에 보낸 목록 응답이 늦게 와도 입찰 결과를 덮지 않는다', async () => {
    const { wrapper, server } = await mountHall({ loginId: 'test_buyer' })
    let releaseOld
    setTransport(async (method, path, options) => {
      const result = await server.handle(method, path, options)
      if (path === '/auctions') await new Promise((resolve) => (releaseOld = resolve))
      return result
    })
    await vi.advanceTimersByTimeAsync(REFRESH_MS)
    await wrapper.get('.bid-form').trigger('submit')
    await flush()

    releaseOld()
    await flush()

    expect(wrapper.find('.leading').exists()).toBe(true)
    wrapper.unmount()
  })

  it('조건으로 거르면 맞는 경매만 보이고, 초기화하면 돌아온다', async () => {
    const { wrapper } = await mountHall()
    await wrapper.get('.filter-toggle').trigger('click')

    await wrapper.get('.grade-stars button:nth-child(5)').trigger('click')
    const count = wrapper.findAll('.auction-card').length
    expect(count).toBeLessThan(4)
    expect(wrapper.get('.filter-count').text()).toBe(`${count}개의 경매`)
    expect(wrapper.get('.filter-badge').text()).toBe('1')
    await wrapper.get('.score-range').setValue(100)
    expect(wrapper.text()).toContain('조건에 맞는 경매가 없어요.')

    await wrapper.get('.reset-filter').trigger('click')
    expect(wrapper.findAll('.auction-card')).toHaveLength(4)
    wrapper.unmount()
  })

  it('낙하산을 타고 내려온 캐릭터가 입찰하면 팻말을 든다', async () => {
    const { wrapper } = await mountHall({ loginId: 'test_buyer' })
    expect(wrapper.find('[data-testid="chute"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(3400)
    expect(wrapper.find('[data-testid="chute"]').exists()).toBe(false)

    await wrapper.get('.bid-form').trigger('submit')
    await flush()

    const buddy = wrapper.get('[data-testid="buddy"]')
    expect(buddy.attributes('data-pose')).toBe('paddle')
    expect(buddy.get('.buddy-bubble').text()).toBe('250!')
    await vi.advanceTimersByTimeAsync(1600)
    expect(buddy.attributes('data-pose')).toBe('stand')
    wrapper.unmount()
  })

  it('입찰 버튼 위에서도 마우스를 따라가 버튼 위쪽 끝에 선다', async () => {
    const { wrapper } = await mountHall({ loginId: 'test_buyer' })
    await vi.advanceTimersByTimeAsync(3400)
    // 마우스 이벤트가 document까지 올라가려면 화면에 붙어 있어야 합니다.
    document.body.appendChild(wrapper.element)
    const button = wrapper.get('.bid-btn').element
    button.getBoundingClientRect = () => ({ left: 600, right: 700, top: 385, bottom: 420 })

    const move = new Event('pointermove', { bubbles: true })
    button.dispatchEvent(Object.assign(move, { clientX: 640, clientY: 400, pointerType: 'mouse' }))
    await vi.advanceTimersByTimeAsync(2000)

    const { style } = wrapper.get('[data-testid="buddy"]').element
    const left = parseFloat(style.left)
    expect(left).toBeGreaterThan(560)
    expect(left).toBeLessThan(640)
    expect(parseFloat(style.top)).toBeLessThan(385)
    expect(parseFloat(style.top)).toBeGreaterThan(285)
    wrapper.unmount()
  })

  it('누르자마자 금액을 외치고, 입찰이 받아들여지지 않으면 거둔다', async () => {
    const { wrapper, server } = await mountHall({ loginId: 'test_buyer' })
    await vi.advanceTimersByTimeAsync(3400)
    let rejectBid
    setTransport((method, path, options) =>
      method === 'POST'
        ? new Promise((_, reject) => {
            rejectBid = reject
          })
        : server.handle(method, path, options),
    )

    await wrapper.get('.bid-form').trigger('submit')
    const buddy = wrapper.get('[data-testid="buddy"]')
    expect(buddy.get('.buddy-bubble').text()).toBe('250!')
    expect(buddy.attributes('data-pose')).toBe('paddle')

    rejectBid(new Error('입찰 실패'))
    await flush()
    expect(buddy.find('.buddy-bubble').exists()).toBe(false)
    expect(buddy.attributes('data-pose')).toBe('stand')
    wrapper.unmount()
  })

  it('화면을 떠나면 남은 타이머가 없다', async () => {
    const { wrapper } = await mountHall()

    wrapper.unmount()

    expect(vi.getTimerCount()).toBe(0)
  })
})
