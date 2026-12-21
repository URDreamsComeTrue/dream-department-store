/**
 * 큰 화면에서는 html에 zoom을 걸어서(usePageZoom) getBoundingClientRect 좌표가 CSS 픽셀과 달라집니다.
 * 날아가는 연출(position: fixed)의 좌표를 맞추려고 그 비율을 구합니다.
 * @param {HTMLElement} body
 */
export function rectScale(body = document.body) {
  const width = body.offsetWidth
  if (!width) {
    return 1
  }
  return body.getBoundingClientRect().width / width || 1
}
