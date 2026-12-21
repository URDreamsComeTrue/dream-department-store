import { request } from '@/api/client'

// 꿈 벽난로 흉몽 쪽지 API (docs/api-spec.md 7장). 로그인 회원만 서버에 저장합니다.

export function fetchNightmareNotes() {
  return request('GET', '/me/nightmare-notes')
}

/** @param {string} content */
export function createNightmareNote(content) {
  return request('POST', '/me/nightmare-notes', { body: { content } })
}

/** @param {string[]} contents 로그인 전에 브라우저에 접어 둔 쪽지 */
export function importNightmareNotes(contents) {
  return request('POST', '/me/nightmare-notes/import', { body: { contents } })
}

/** @param {number} noteId */
export function deleteNightmareNote(noteId) {
  return request('DELETE', `/me/nightmare-notes/${noteId}`)
}
