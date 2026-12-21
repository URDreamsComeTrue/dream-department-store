import { afterEach, describe, expect, it } from 'vitest'
import { loginAs, resetTransport, useTestServer } from './testServer'

describe('목업 서버 흉몽 쪽지 API', () => {
  afterEach(resetTransport)

  it('로그인하지 않으면 쪽지를 저장할 수 없다', async () => {
    const { server } = useTestServer()

    await expect(
      server.handle('POST', '/me/nightmare-notes', { body: { content: '쫓기는 꿈' } }),
    ).rejects.toMatchObject({ status: 401 })
  })

  it('쪽지를 접고, 브라우저 쪽지를 옮기고, 최신순으로 본다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')

    await server.handle('POST', '/me/nightmare-notes', { body: { content: '첫 쪽지' } })
    const imported = await server.handle('POST', '/me/nightmare-notes/import', {
      body: { contents: ['옮긴 쪽지 하나', '옮긴 쪽지 둘'] },
    })
    const { notes } = await server.handle('GET', '/me/nightmare-notes')

    expect(imported.imported).toBe(2)
    expect(notes.map((note) => note.content)).toEqual(['옮긴 쪽지 둘', '옮긴 쪽지 하나', '첫 쪽지'])
  })

  it('남의 쪽지는 지울 수 없고 404로 숨긴다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_seller')
    const note = await server.handle('POST', '/me/nightmare-notes', {
      body: { content: '판매자 쪽지' },
    })
    await loginAs(server, 'test_buyer')

    await expect(server.handle('DELETE', `/me/nightmare-notes/${note.id}`)).rejects.toMatchObject({
      status: 404,
    })
  })

  it('1자 쪽지는 거절한다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')

    await expect(
      server.handle('POST', '/me/nightmare-notes', { body: { content: '꿈' } }),
    ).rejects.toMatchObject({ status: 400 })
  })
})
