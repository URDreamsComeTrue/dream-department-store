import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '@/api/ApiError'
import { setTransport } from '@/api/client'
import { loginAs, resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import { mountWithPlugins, settle } from '@/components/__tests__/testMount'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useFireplaceStore } from '@/stores/fireplace'
import { useSessionStore } from '@/stores/session'
import DreamReceptionView from '@/views/DreamReceptionView.vue'

const GOOD_DREAM = '시험장 문이 하나씩 열리고 따뜻한 빛이 쏟아졌어요.'
const BAD_DREAM = '괴물에게 쫓기다가 떨어지는 무서운 꿈이었어요.'

async function classify(wrapper, text) {
  await wrapper.get('#today-dream').setValue(text)
  await wrapper.get('.classify-btn').trigger('click')
  await settle()
}

function buttonByText(wrapper, text) {
  return wrapper.findAll('.result-card button').find((button) => button.text() === text)
}

describe('DreamReceptionView', () => {
  beforeEach(() => {
    window.localStorage.clear()
  })

  afterEach(resetTransport)

  it('분류하면 결과를 보여 주고 입력 칸을 비우며, 남은 횟수가 있으면 다음 꿈을 바로 적을 수 있다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })

    await classify(wrapper, GOOD_DREAM)

    expect(wrapper.get('.result-card h3').text()).toContain('길몽')
    expect(wrapper.get('.buddy-bubble').text()).toBe('야호! 길몽이다')
    const button = wrapper.get('.classify-btn')
    expect(button.text()).toBe('다시 알아보기 · 오늘 2번 남음')
    expect(button.attributes('disabled')).toBeUndefined()
    expect(wrapper.get('#today-dream').element.value).toBe('')
    expect(wrapper.get('#today-dream').attributes('readonly')).toBeUndefined()
    wrapper.unmount()
  })

  it('다음 꿈을 적는 동안에도 결과는 남아 있고, 보관하면 풀이한 꿈이 저장된다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })
    await useSessionStore().load()
    await classify(wrapper, GOOD_DREAM)

    await wrapper.get('#today-dream').setValue(BAD_DREAM)
    await buttonByText(wrapper, '보관하기').trigger('click')
    await settle()

    expect(state().dreams.some((dream) => dream.content === GOOD_DREAM)).toBe(true)
    expect(state().dreams.some((dream) => dream.content === BAD_DREAM)).toBe(false)
    expect(wrapper.get('#today-dream').element.value).toBe(BAD_DREAM)
    wrapper.unmount()
  })

  it('풀이에 실패하면 적은 꿈을 지우지 않는다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })
    setTransport(() => Promise.reject(new ApiError(503, 'D001', '꿈의 기운을 읽지 못했어요.')))

    await classify(wrapper, GOOD_DREAM)

    expect(wrapper.find('.result-card').exists()).toBe(false)
    expect(wrapper.get('#today-dream').element.value).toBe(GOOD_DREAM)
    expect(wrapper.get('#today-dream').attributes('readonly')).toBeUndefined()
    wrapper.unmount()
  })

  it('이어서 다음 꿈을 풀이하면 결과가 바뀌고, 하루 세 번을 다 쓰면 "오늘의 꿈 접수 완료"로 잠근다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })

    await classify(wrapper, GOOD_DREAM)
    await classify(wrapper, BAD_DREAM)
    expect(wrapper.get('.result-card h3').text()).toContain('흉몽')
    expect(wrapper.get('.classify-btn').text()).toBe('다시 알아보기 · 오늘 1번 남음')
    await classify(wrapper, GOOD_DREAM)

    const button = wrapper.get('.classify-btn')
    expect(button.text()).toBe('✓ 오늘의 꿈 접수 완료')
    expect(button.attributes('disabled')).toBeDefined()
    expect(wrapper.get('#today-dream').attributes('readonly')).toBeDefined()
    wrapper.unmount()
  })

  it('5자보다 짧으면 분류를 요청하지 않는다', async () => {
    const { state } = useTestServer()
    const { wrapper } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })

    await classify(wrapper, '꿈')

    expect(wrapper.find('.result-card').exists()).toBe(false)
    expect(state().classificationUsage).toHaveLength(0)
    wrapper.unmount()
  })

  it('오늘 세 번을 이미 썼으면 접수 마감으로 잠근다', async () => {
    const { server } = useTestServer()
    for (let i = 0; i < 3; i += 1) {
      await server.handle('POST', '/dreams/classifications', { body: { content: BAD_DREAM } })
    }
    const { wrapper } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })

    await classify(wrapper, GOOD_DREAM)

    expect(wrapper.get('.classify-btn').text()).toBe('오늘의 접수 마감')
    expect(wrapper.get('[data-testid="mc-line"]').text()).toContain('내일 또 만나요')
    wrapper.unmount()
  })

  it('비로그인으로 보관하면 로그인 창을 열고, 로그인하면 이어서 보관한다', async () => {
    const { state } = useTestServer()
    const { wrapper } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })
    await classify(wrapper, GOOD_DREAM)

    await buttonByText(wrapper, '보관하기').trigger('click')
    expect(useAuthDialogStore().isOpen).toBe(true)

    await useSessionStore().login({ loginIdOrEmail: 'test_buyer', password: 'test1234' })
    await settle()

    expect(state().dreams.filter((dream) => dream.content === GOOD_DREAM)).toHaveLength(1)
    expect(buttonByText(wrapper, '보관됨 · 마이페이지에서 보기')).toBeDefined()
    wrapper.unmount()
  })

  it('흉몽은 벽난로에서 태우기만 고를 수 있고, 저장 없이 벽난로로 넘긴다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper, router } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })
    await classify(wrapper, BAD_DREAM)
    // 화면 이동(지연 로딩)까지 기다리지 않고, 어디로 가라고 했는지만 봅니다.
    const push = vi.spyOn(router, 'push').mockResolvedValue()

    await buttonByText(wrapper, '벽난로에서 태우기').trigger('click')
    await settle()

    expect(push).toHaveBeenCalledWith({ name: 'fireplace' })
    expect(useFireplaceStore().takePendingBurn()).toBe(BAD_DREAM)
    expect(state().dreams.some((dream) => dream.content === BAD_DREAM)).toBe(false)
    wrapper.unmount()
  })

  it('길몽을 진열장에 맡기면 봉인해서 올리고 진열장으로 안내한다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper, router } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })
    await useSessionStore().load()
    await classify(wrapper, GOOD_DREAM)
    const push = vi.spyOn(router, 'push').mockResolvedValue()

    await buttonByText(wrapper, '진열장에 맡기기').trigger('click')
    await settle()
    await wrapper.get('.seal-btn').trigger('click')
    await settle()

    const dream = state().dreams.find((item) => item.content === GOOD_DREAM)
    expect(dream.status).toBe('SEALED')
    expect(state().bubbles.some((bubble) => bubble.dreamId === dream.id)).toBe(true)
    expect(push).toHaveBeenCalledWith({
      name: 'bubble-showcase',
      query: { listed: state().bubbles.at(-1).id },
    })
    wrapper.unmount()
  })

  it('잔잔한 꿈과 흉몽에는 진열장에 맡기기 버튼이 없다', async () => {
    useTestServer()
    const { wrapper } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })

    await classify(wrapper, BAD_DREAM)

    expect(buttonByText(wrapper, '진열장에 맡기기')).toBeUndefined()
    wrapper.unmount()
  })

  it('길몽은 경매 점수를 보고 특별관에 올릴 수 있다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { wrapper, router } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })
    await useSessionStore().load()
    await classify(wrapper, GOOD_DREAM)
    const push = vi.spyOn(router, 'push').mockResolvedValue()

    await buttonByText(wrapper, '경매 점수 보기').trigger('click')
    expect(wrapper.get('.auction-grade').text()).toMatch(/성급 꿈방울\s*AI 감정 \d+점/)
    const auctionButton = wrapper.get('.auction-btn')
    auctionButton.trigger('click')
    auctionButton.trigger('click')
    await settle()

    const dream = state().dreams.find((item) => item.content === GOOD_DREAM)
    expect(dream.status).toBe('AUCTIONED')
    expect(state().auctions.filter((item) => item.dreamId === dream.id)).toHaveLength(1)
    expect(push).toHaveBeenCalledWith({ name: 'auction' })
    wrapper.unmount()
  })

  it('비로그인으로 경매에 올리면 로그인한 뒤 이어서 올린다', async () => {
    const { state } = useTestServer()
    const { wrapper, router } = await mountWithPlugins(DreamReceptionView, { path: '/dream' })
    await classify(wrapper, GOOD_DREAM)
    vi.spyOn(router, 'push').mockResolvedValue()
    await buttonByText(wrapper, '경매 점수 보기').trigger('click')
    await wrapper.get('.auction-btn').trigger('click')
    expect(useAuthDialogStore().isOpen).toBe(true)

    await useSessionStore().login({ loginIdOrEmail: 'test_buyer', password: 'test1234' })
    await settle()

    expect(state().dreams.find((item) => item.content === GOOD_DREAM).status).toBe('AUCTIONED')
    wrapper.unmount()
  })
})
