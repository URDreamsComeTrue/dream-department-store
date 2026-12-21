import { onScopeDispose } from 'vue'

/**
 * setInterval을 시작하고, 화면이 사라지면 자동으로 멈춥니다.
 * @param {() => void} callback
 * @param {number} ms
 */
export function useInterval(callback, ms) {
  let id = setInterval(callback, ms)

  function stop() {
    clearInterval(id)
    id = null
  }

  onScopeDispose(stop)

  return { stop }
}
