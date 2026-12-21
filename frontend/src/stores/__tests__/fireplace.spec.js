import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import { useFireplaceStore } from '@/stores/fireplace'
import { useSessionStore } from '@/stores/session'
import { GUEST_NOTES_KEY } from '@/utils/guestNoteStorage'

describe('fireplace 스토어', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    window.localStorage.clear()
  })

  afterEach(() => {
    resetTransport()
    window.localStorage.clear()
  })

  it('비로그인 쪽지는 서버 없이 이 브라우저에만 남는다', async () => {
    const { state } = useTestServer()
    const fireplace = useFireplaceStore()

    await fireplace.fold('  쫓기는 꿈을 꿨어요  ')

    expect(fireplace.notes[0]).toMatchObject({ content: '쫓기는 꿈을 꿨어요', guest: true })
    expect(JSON.parse(window.localStorage.getItem(GUEST_NOTES_KEY))).toHaveLength(1)
    expect(state().notes).toHaveLength(0)
  })

  it('로그인하면 브라우저 쪽지를 계정으로 한 번만 옮긴다 (동시에 불러도)', async () => {
    const { state } = useTestServer()
    const fireplace = useFireplaceStore()
    await fireplace.fold('로그인 전에 접은 쪽지')
    await useSessionStore().login({ loginIdOrEmail: 'test_buyer', password: 'test1234' })

    const [moved, again] = await Promise.all([fireplace.load(), fireplace.load()])

    expect(moved).toBe(1)
    expect(again).toBe(1)
    expect(state().notes.map((note) => note.content)).toEqual(['로그인 전에 접은 쪽지'])
    expect(window.localStorage.getItem(GUEST_NOTES_KEY)).toBeNull()
    expect(fireplace.notes.map((note) => note.content)).toEqual(['로그인 전에 접은 쪽지'])
  })

  it('불에 던진 회원 쪽지는 서버에서도 지운다', async () => {
    const { state } = useTestServer()
    const fireplace = useFireplaceStore()
    await useSessionStore().login({ loginIdOrEmail: 'test_buyer', password: 'test1234' })
    await fireplace.fold('태울 쪽지')

    await fireplace.remove(fireplace.notes[0])

    expect(state().notes).toHaveLength(0)
    expect(fireplace.notes).toHaveLength(0)
  })

  it('바로 태우기로 넘겨받은 꿈은 저장하지 않는 임시 쪽지가 된다', async () => {
    const { state } = useTestServer()
    const fireplace = useFireplaceStore()

    fireplace.queueBurn('무서운 꿈')
    const note = fireplace.takePendingBurn()

    expect(note).toMatchObject({ content: '무서운 꿈', transient: true })
    expect(fireplace.takePendingBurn()).toBeNull()
    expect(state().notes).toHaveLength(0)
    expect(window.localStorage.getItem(GUEST_NOTES_KEY)).toBeNull()
  })
})
