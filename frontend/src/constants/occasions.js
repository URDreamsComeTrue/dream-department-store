// 첫 화면 안내 NPC 메뉴. 상황(Occasion)을 고르면 어울리는 방울 태그(tag)를 안내합니다.
// 태그 이름과 색은 기획이 바뀔 수 있으므로 이 파일 한 곳에서만 관리합니다.

export const BUBBLE_TAG_COLORS = Object.freeze({
  '합격 응원': '#F2C85B',
  새출발: '#6FC8DD',
  인연: '#EE91B6',
  풍요: '#EC9A4E',
  건강: '#7FCB8C',
  태몽: '#A98BE6',
})

export const OCCASIONS = Object.freeze([
  {
    label: '시험·면접',
    tag: '합격 응원',
    line: '그런 날엔 금빛 합격 응원 방울이 어울려요. 진열장에 먼저 모아 둘게요!',
  },
  {
    label: '이직·이사',
    tag: '새출발',
    line: '새로운 곳으로 가는군요. 물빛 새출발 방울들을 보여 드릴게요.',
  },
  { label: '고백·만남', tag: '인연', line: '설레는 날이네요. 분홍빛 인연 방울을 골라 보세요.' },
  {
    label: '사업·월급날',
    tag: '풍요',
    line: '애쓴 만큼 거두길 바라요. 호박빛 풍요 방울이 기다려요.',
  },
  {
    label: '회복·휴식',
    tag: '건강',
    line: '숨 고를 때가 필요하죠. 풀빛 건강 방울을 모아 둘게요.',
  },
  {
    label: '아기 소식',
    tag: '태몽',
    line: '반가운 소식을 기다리는군요. 보랏빛 태몽 방울을 보여 드릴게요.',
  },
])

export const GUIDE_WELCOME_LINE =
  '어서 오세요. 1층 접수처에서 오늘 꾼 꿈을 적으면 제가 다음 방을 안내할게요!'
