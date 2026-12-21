import { onScopeDispose, reactive } from 'vue'
import { STAR_CATCHER_SECONDS } from '@/constants/policy'
import { advanceItems, clampBasket, spawnDelay, spawnItem } from '@/utils/starCatcher'

/**
 * 별빛 잡기 한 판을 돌립니다. 초 세기(setInterval), 물건 내보내기(setTimeout),
 * 떨어뜨리기(requestAnimationFrame)를 여기서 시작하고 멈춥니다. 화면이 사라지면 모두 정리합니다.
 *
 * @param {{ onFinish: (stars: number) => void, random?: () => number }} options
 *   onFinish: 30초를 다 채웠을 때만 부릅니다. 중간에 멈추면 부르지 않습니다.
 */
export function useStarCatcher({ onFinish, random = Math.random }) {
  const game = reactive({
    running: false,
    secondsLeft: STAR_CATCHER_SECONDS,
    score: 0,
    items: [],
    basketX: 0,
    message: '',
  })
  let field = { width: 0, height: 0 }
  let tick = null
  let spawner = null
  let frame = null
  let startedAt = 0
  let lastFrameAt = 0
  let nextId = 0

  function clearTimers() {
    clearInterval(tick)
    clearTimeout(spawner)
    cancelAnimationFrame(frame)
    tick = null
    spawner = null
    frame = null
  }

  function progress() {
    return Math.min(1, (Date.now() - startedAt) / (STAR_CATCHER_SECONDS * 1000))
  }

  function spawn() {
    if (!game.running) return
    nextId += 1
    game.items.push(spawnItem(nextId, progress(), field.width, field.height, random))
    spawner = setTimeout(spawn, spawnDelay(progress()))
  }

  function step(timestamp) {
    if (!game.running) return
    const dt = lastFrameAt ? Math.min(0.1, (timestamp - lastFrameAt) / 1000) : 0
    lastFrameAt = timestamp
    const result = advanceItems(game.items, dt, {
      arenaHeight: field.height,
      basketX: game.basketX,
    })
    game.items = result.items
    game.score += result.stars
    if (result.bad) {
      game.message = `${result.bad === 'fire' ? '불이' : '쓰레기가'} 바구니에 닿았어요. 별빛만 모아 주세요.`
    }
    frame = requestAnimationFrame(step)
  }

  /** @param {{ width: number, height: number }} size 게임장 크기(px) */
  function start(size) {
    if (game.running) return
    field = size
    game.running = true
    game.secondsLeft = STAR_CATCHER_SECONDS
    game.score = 0
    game.items = []
    game.basketX = size.width / 2
    game.message = '바구니를 움직여 별빛 ✦만 받아 주세요!'
    startedAt = Date.now()
    lastFrameAt = 0
    tick = setInterval(() => {
      game.secondsLeft -= 1
      if (game.secondsLeft <= 0) finish()
    }, 1000)
    spawn()
    frame = requestAnimationFrame(step)
  }

  function finish() {
    clearTimers()
    game.running = false
    game.items = []
    onFinish(game.score)
  }

  /** 중간에 멈춥니다. 별빛과 횟수는 그대로입니다. */
  function stop() {
    if (!game.running) return
    clearTimers()
    game.running = false
    game.items = []
    game.message = '게임을 멈췄어요. 별빛과 횟수는 그대로예요.'
  }

  /** @param {number} x 게임장 왼쪽 기준 바구니 가운데 좌표 */
  function moveBasket(x) {
    if (game.running) game.basketX = clampBasket(x, field.width)
  }

  onScopeDispose(stop)

  return { game, start, stop, moveBasket }
}
