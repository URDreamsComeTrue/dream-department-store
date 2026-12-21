import { ref } from 'vue'
import { defineStore } from 'pinia'
import * as nightmareApi from '@/api/nightmareApi'
import { useSessionStore } from '@/stores/session'
import { readGuestNotes, writeGuestNotes } from '@/utils/guestNoteStorage'

/**
 * 꿈 벽난로의 흉몽 쪽지함입니다.
 * 로그인 회원 쪽지는 서버(GET/POST/DELETE /me/nightmare-notes), 비로그인 쪽지는 이 브라우저에 둡니다.
 * 오늘의 꿈에서 "바로 태우기"를 고르면 저장 없이 연출만 하도록 pendingBurn으로 넘겨받습니다.
 */
export const useFireplaceStore = defineStore('fireplace', () => {
  const session = useSessionStore()
  /** @type {import('vue').Ref<{ key: string, id?: number, content: string, guest?: boolean, transient?: boolean }[]>} */
  const notes = ref([])
  const pendingBurn = ref('')
  let loading = null
  let guestSeq = 0

  function storage() {
    return window.localStorage
  }

  async function loadNow() {
    if (!session.isLoggedIn) {
      notes.value = readGuestNotes(storage()).map((note) => ({
        ...note,
        key: note.id,
        guest: true,
      }))
      return 0
    }
    let moved = 0
    const guestNotes = readGuestNotes(storage())
    if (guestNotes.length) {
      const result = await nightmareApi.importNightmareNotes(guestNotes.map((note) => note.content))
      writeGuestNotes(storage(), [])
      moved = result.imported
    }
    const { notes: saved } = await nightmareApi.fetchNightmareNotes()
    notes.value = saved.map((note) => ({ key: `n${note.id}`, id: note.id, content: note.content }))
    return moved
  }

  /**
   * 쪽지함을 새로 읽습니다. 로그인했고 브라우저에 접어 둔 쪽지가 있으면 계정으로 옮깁니다.
   * 동시에 여러 번 불려도 한 번만 실행해서 같은 쪽지가 두 번 옮겨지지 않게 합니다.
   * @returns {Promise<number>} 계정으로 옮긴 쪽지 수
   */
  function load() {
    if (!loading) {
      loading = loadNow().finally(() => {
        loading = null
      })
    }
    return loading
  }

  /** @param {string} content */
  async function fold(content) {
    const text = content.trim()
    if (session.isLoggedIn) {
      const note = await nightmareApi.createNightmareNote(text)
      notes.value = [{ key: `n${note.id}`, id: note.id, content: note.content }, ...notes.value]
      return
    }
    guestSeq += 1
    const note = { id: `g${Date.now().toString(36)}-${guestSeq}`, content: text }
    notes.value = [{ ...note, key: note.id, guest: true }, ...notes.value]
    writeGuestNotes(storage(), guestNotesOf(notes.value))
  }

  /** 불에 던진 쪽지를 지웁니다. 서버 쪽지는 서버에서 먼저 지운 뒤 화면에서 뺍니다. */
  async function remove(note) {
    if (note.id !== undefined && !note.guest) {
      await nightmareApi.deleteNightmareNote(note.id)
    }
    notes.value = notes.value.filter((item) => item.key !== note.key)
    if (note.guest) {
      writeGuestNotes(storage(), guestNotesOf(notes.value))
    }
  }

  /** 오늘의 꿈 "바로 태우기": 저장하지 않고 벽난로에서 태우는 연출만 합니다. */
  function queueBurn(text) {
    pendingBurn.value = text
  }

  /** 넘겨받은 꿈이 있으면 저장하지 않는 임시 쪽지로 맨 앞에 올리고 돌려줍니다. */
  function takePendingBurn() {
    const text = pendingBurn.value
    pendingBurn.value = ''
    if (!text) {
      return null
    }
    const note = { key: 'instant', content: text, transient: true }
    notes.value = [note, ...notes.value.filter((item) => item.key !== 'instant')]
    return note
  }

  return { notes, load, fold, remove, queueBurn, takePendingBurn }
})

function guestNotesOf(list) {
  return list.filter((note) => note.guest).map(({ id, content }) => ({ id, content }))
}
