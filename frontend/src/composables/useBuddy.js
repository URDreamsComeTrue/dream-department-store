import { onScopeDispose, reactive } from 'vue'
import { useTimers } from '@/composables/useTimers'

const STEP_MS = 170

/** 시스템에서 "동작 줄이기"를 켰는지. 켰으면 걷기 같은 큰 움직임을 건너뜁니다. */
export function prefersReducedMotion() {
  return window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false
}

/**
 * 화면에 나온 내 캐릭터(버디) 하나의 포즈, 말풍선, 위치를 조종합니다. 그림은 BuddyCharacter.vue가 그립니다.
 * 새 동작을 시키면 앞 동작의 "잠시 뒤 되돌리기"는 무시되어, 빠르게 눌러도 포즈가 엉키지 않습니다.
 * 타이머는 화면이 사라지면 모두 정리됩니다.
 */
export function useBuddy() {
  const timers = useTimers()
  const state = reactive({
    pose: 'stand',
    /** 부모 안에서의 위치(px). null이면 화면의 CSS가 정합니다. */
    x: null,
    y: null,
    /** 지금 위치로 옮겨 가는 시간 */
    moveMs: 0,
    walking: false,
    /** 한 번 재생하고 끝나는 몸짓: hop, land, shiver */
    reaction: '',
    bubble: '',
    /** 같은 말을 다시 해도 말풍선이 다시 튀어나오게 하는 번호 */
    bubbleId: 0,
    /** 쪽지를 쥐고 있는지 */
    carrying: false,
  })
  let poseNo = 0
  let reactionNo = 0
  let walkNo = 0
  let stepTimer = null

  function stopSteps() {
    clearInterval(stepTimer)
    stepTimer = null
  }

  /**
   * @param {string} name utils/buddyPose.js의 포즈
   * @param {number} [ms] 주면 그 시간 뒤에 다시 섭니다.
   */
  function pose(name, ms) {
    poseNo += 1
    const no = poseNo
    state.pose = name
    if (ms) {
      timers.later(() => {
        if (no === poseNo) state.pose = 'stand'
      }, ms)
    }
  }

  /** @param {string} text @param {number} [ms] */
  function say(text, ms = 1600) {
    state.bubbleId += 1
    const id = state.bubbleId
    state.bubble = text
    timers.later(() => {
      if (id === state.bubbleId) state.bubble = ''
    }, ms)
  }

  function hush() {
    state.bubbleId += 1
    state.bubble = ''
  }

  /** @param {'hop' | 'land' | 'shiver'} name @param {number} [ms] */
  function react(name, ms = 600) {
    reactionNo += 1
    const no = reactionNo
    state.reaction = name
    timers.later(() => {
      if (no === reactionNo) state.reaction = ''
    }, ms)
  }

  /** 걷지 않고 그 자리에 바로 놓습니다. 걷는 중이었으면 멈춥니다. */
  function place(x, y = state.y) {
    walkNo += 1
    stopSteps()
    state.walking = false
    state.moveMs = 0
    state.x = x
    state.y = y
  }

  /**
   * 그 자리까지 걸어갑니다. 도착하면 true로 끝나고, 도중에 다른 곳으로 가게 되면 끝나지 않습니다.
   * @param {{ x: number, y?: number | null }} to
   * @param {number} ms
   * @returns {Promise<true>}
   */
  function walkTo({ x, y = state.y }, ms) {
    walkNo += 1
    const no = walkNo
    stopSteps()
    state.walking = true
    state.moveMs = ms
    state.x = x
    state.y = y
    pose('stand')
    stepTimer = setInterval(() => pose(state.pose === 'step' ? 'stand' : 'step'), STEP_MS)
    return new Promise((resolve) => {
      timers.later(() => {
        if (no !== walkNo) return
        stopSteps()
        state.walking = false
        pose('stand')
        resolve(true)
      }, ms)
    })
  }

  onScopeDispose(stopSteps)

  return { state, pose, say, hush, react, place, walkTo }
}
