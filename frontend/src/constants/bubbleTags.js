// 방울 태그(tag) 6종의 이름, 색, 진열장 소원 문구입니다. 기획이 바뀔 수 있으므로 이 파일 한 곳에서만 관리합니다.
// 서버는 태그 이름만 검증하고, 색과 문구는 화면이 정합니다. (docs/api-spec.md 1장)

export const BUBBLE_TAG_COLORS = Object.freeze({
  '합격 응원': '#F2C85B',
  새출발: '#6FC8DD',
  인연: '#EE91B6',
  풍요: '#EC9A4E',
  건강: '#7FCB8C',
  태몽: '#A98BE6',
})

export const BUBBLE_TAGS = Object.freeze(Object.keys(BUBBLE_TAG_COLORS))

/** 목록에 없는 태그가 오면 쓰는 색 */
export const FALLBACK_TAG_COLOR = '#FFE27A'

export const BUBBLE_TAG_WISHES = Object.freeze({
  '합격 응원': '오래 준비한 날을 앞둔 당신에게',
  새출발: '새로운 길 앞에 선 당신에게',
  인연: '반가운 소식을 기다리는 당신에게',
  풍요: '애쓴 만큼 거두고 싶은 당신에게',
  건강: '숨 고를 틈이 필요한 당신에게',
  태몽: '새 생명을 기다리는 당신에게',
})

/** @param {string | null | undefined} tag */
export function tagColor(tag) {
  return BUBBLE_TAG_COLORS[tag] ?? FALLBACK_TAG_COLOR
}
