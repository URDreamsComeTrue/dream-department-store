import { onScopeDispose, ref } from 'vue'

const DEFAULT_CHAR_MS = 35
const DEFAULT_DONE_DELAY_MS = 700

/**
 * 대사를 한 글자씩 보여 주는 타자기 효과입니다.
 * 컴포넌트가 사라지면(onScopeDispose) 남은 타이머를 모두 정리해서 메모리 누수가 생기지 않습니다.
 *
 * @param {{ charMs?: number, doneDelayMs?: number }} [options]
 */
export function useTypewriter(options = {}) {
  const charMs = options.charMs ?? DEFAULT_CHAR_MS
  const doneDelayMs = options.doneDelayMs ?? DEFAULT_DONE_DELAY_MS

  const text = ref('')
  const isTyping = ref(false)
  let typingTimer = null
  let doneTimer = null

  function stop() {
    clearInterval(typingTimer)
    clearTimeout(doneTimer)
    typingTimer = null
    doneTimer = null
    isTyping.value = false
  }

  /**
   * @param {string} fullText 보여 줄 대사
   * @param {() => void} [onDone] 대사를 다 보여 주고 잠시 뒤 실행할 함수
   */
  function say(fullText, onDone) {
    stop()
    text.value = ''
    isTyping.value = true
    let shown = 0
    typingTimer = setInterval(() => {
      shown += 1
      text.value = fullText.slice(0, shown)
      if (shown >= fullText.length) {
        clearInterval(typingTimer)
        typingTimer = null
        isTyping.value = false
        if (onDone) {
          doneTimer = setTimeout(onDone, doneDelayMs)
        }
      }
    }, charMs)
  }

  onScopeDispose(stop)

  return { text, isTyping, say, stop }
}
