/*
 * 로그인하지 않고 접은 흉몽 쪽지는 서버를 거치지 않고 이 브라우저에만 둡니다. (F26)
 * 로그인하면 POST /me/nightmare-notes/import로 계정에 옮기고 여기서는 지웁니다.
 */

export const GUEST_NOTES_KEY = 'mongsang-guest-notes-v1'

/**
 * @param {Pick<Storage, 'getItem'>} storage
 * @returns {{ id: string, content: string }[]}
 */
export function readGuestNotes(storage) {
  try {
    const saved = JSON.parse(storage.getItem(GUEST_NOTES_KEY) ?? '[]')
    return Array.isArray(saved)
      ? saved.filter((note) => typeof note?.id === 'string' && typeof note?.content === 'string')
      : []
  } catch {
    return []
  }
}

/**
 * @param {Pick<Storage, 'setItem' | 'removeItem'>} storage
 * @param {{ id: string, content: string }[]} notes
 */
export function writeGuestNotes(storage, notes) {
  try {
    if (notes.length) {
      storage.setItem(GUEST_NOTES_KEY, JSON.stringify(notes))
    } else {
      storage.removeItem(GUEST_NOTES_KEY)
    }
  } catch {
    // 저장 공간이 없으면 이번 화면에서만 쪽지가 남습니다.
  }
}
