import { ref } from 'vue'
import { defineStore } from 'pinia'

/**
 * 오늘의 꿈에서 벽난로로 태울 꿈을 넘겨주는 자리입니다.
 * 흉몽은 서버에도 브라우저에도 저장하지 않으므로, 화면을 옮기는 동안만 메모리에 들고 있습니다.
 */
export const useFireplaceStore = defineStore('fireplace', () => {
  const pendingBurn = ref('')

  /** @param {string} text 벽난로 화면이 열리면 바로 태울 꿈 */
  function queueBurn(text) {
    pendingBurn.value = text
  }

  /** 넘겨받은 꿈을 꺼내면서 비웁니다. 없으면 빈 문자열 */
  function takePendingBurn() {
    const text = pendingBurn.value
    pendingBurn.value = ''
    return text
  }

  return { queueBurn, takePendingBurn }
})
