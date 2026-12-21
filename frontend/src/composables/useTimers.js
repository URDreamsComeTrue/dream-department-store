import { onScopeDispose } from 'vue'

/**
 * 연출용 setTimeout을 모아 두었다가 화면이 사라지면 한꺼번에 지웁니다.
 * 화면을 떠난 뒤에 남은 타이머가 사라진 요소를 건드리거나 메모리를 붙잡지 않게 합니다.
 */
export function useTimers() {
  const ids = new Set()

  /**
   * @param {() => void} callback
   * @param {number} ms
   */
  function later(callback, ms) {
    const id = setTimeout(() => {
      ids.delete(id)
      callback()
    }, ms)
    ids.add(id)
    return id
  }

  /** @param {number} ms */
  function wait(ms) {
    return new Promise((resolve) => later(resolve, ms))
  }

  function clearAll() {
    ids.forEach((id) => clearTimeout(id))
    ids.clear()
  }

  onScopeDispose(clearAll)

  return { later, wait, clearAll }
}
