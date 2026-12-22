/**
 * 시드가 같으면 항상 같은 순서의 수를 돌려주는 난수 생성기(선형 합동법)입니다.
 * 별 배치처럼 "무작위처럼 보이지만 매번 같아야 하는" 곳에 씁니다. 테스트에서도 결과가 고정됩니다.
 *
 * @param {number} seed 시작 값
 * @returns {() => number} 호출할 때마다 0 이상 2^32 미만의 정수를 돌려주는 함수
 */
export function createSeededRandom(seed) {
  let state = seed >>> 0
  return () => {
    state = (Math.imul(state, 1664525) + 1013904223) >>> 0
    return state
  }
}
