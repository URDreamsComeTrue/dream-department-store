import { ref } from 'vue'
import { defineStore } from 'pinia'

const TOAST_MS = 2400

/** 화면 아래에 잠깐 뜨는 안내 문구입니다. 새 문구가 오면 이전 타이머를 지우고 다시 셉니다. */
export const useToastStore = defineStore('toast', () => {
  const message = ref('')
  let timer = null

  function hide() {
    clearTimeout(timer)
    timer = null
    message.value = ''
  }

  /** @param {string} text */
  function show(text) {
    clearTimeout(timer)
    message.value = text
    timer = setTimeout(hide, TOAST_MS)
  }

  return { message, show, hide }
})
