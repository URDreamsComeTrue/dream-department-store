import { mockPasswordHash } from '@/api/mock/mockPassword'

/*
 * 목업 서버를 처음 열 때 넣어 두는 데이터입니다. (시안의 예시 꿈과 테스트 계정)
 * 테스트 계정 비밀번호는 모두 test1234 입니다.
 */

export const TEST_PASSWORD = 'test1234'

const SAMPLE_DREAMS = [
  {
    tag: '합격 응원',
    mood: '설렘',
    content:
      '시험장으로 가는 긴 복도를 걷는데, 앞에 있던 문들이 내가 다가가기도 전에 하나씩 열렸어요. 마지막 문 너머에서 따뜻한 빛이 쏟아졌어요.',
    reading:
      '문이 열리는 꿈은 막혀 있던 길이 트이는 상징으로 풀이되곤 해요. 스스로 열리는 문은 애쓰던 일이 순리대로 풀린다는 뜻으로 읽혀요.',
  },
  {
    tag: '합격 응원',
    mood: '단단함',
    content:
      '하얀 계단을 오르는데 한 칸 오를 때마다 발걸음이 더 가벼워졌어요. 끝에는 별이 가득한 하늘이 있었어요.',
    reading:
      '계단을 오르는 꿈은 한 단계 올라서는 성취의 상징으로 여겨져요. 가벼워지는 발걸음은 노력이 결실로 이어진다는 뜻으로 읽혀요.',
  },
  {
    tag: '새출발',
    mood: '맑음',
    content:
      '마당 한가운데서 맑은 샘이 솟더니 금세 발끝까지 차올랐어요. 물이 너무 맑아서 바닥의 돌까지 다 보였어요.',
    reading:
      '맑은 물이 솟는 꿈은 새로운 기운이 들어오는 시작의 상징으로 여겨져요. 물이 맑을수록 마음이 가벼워지는 흐름으로 읽혀요.',
  },
  {
    tag: '새출발',
    mood: '고요',
    content:
      '바닷가를 맨발로 걸었는데, 작은 파도가 내가 좋아하는 색의 돌을 하나씩 발밑으로 데려왔어요.',
    reading:
      '파도가 무언가를 데려오는 꿈은 기다리던 기회가 다가오는 상징으로 풀이돼요. 잔잔한 물결은 서두르지 않아도 된다는 뜻으로 읽혀요.',
  },
  {
    tag: '인연',
    mood: '따뜻함',
    content:
      '모르는 우체부가 내 이름이 적힌 편지 꾸러미를 건네주었어요. 봉투마다 다른 꽃 향기가 났어요.',
    reading:
      '편지를 받는 꿈은 반가운 소식이나 새로운 만남의 상징으로 풀이돼요. 향기가 나는 편지는 따뜻한 인연으로 이어진다는 뜻으로 읽혀요.',
  },
  {
    tag: '풍요',
    mood: '넉넉함',
    content: '벼가 가득 익은 들판을 걷는데, 작은 돼지 한 마리가 계속 내 뒤를 따라왔어요.',
    reading:
      '익은 곡식과 돼지는 우리 풍습에서 대표적인 풍요의 상징이에요. 무언가가 나를 따라오는 장면은 복이 스스로 찾아온다는 뜻으로 읽혀요.',
  },
  {
    tag: '건강',
    mood: '가뿐함',
    content:
      '높은 산에 올랐는데 하나도 힘들지 않았어요. 꼭대기에서 크게 숨을 쉬자 몸이 가벼워지는 느낌이었어요.',
    reading:
      '높은 곳에 가뿐히 오르는 꿈은 기운이 차오르는 상징으로 풀이돼요. 시원한 숨은 답답하던 것이 풀린다는 뜻으로 읽혀요.',
  },
  {
    tag: '태몽',
    mood: '포근함',
    content:
      '초승달 아래에서 작은 씨앗을 두 손으로 감쌌더니, 씨앗이 반짝이며 잎을 펼치고 정원 가득 꽃이 피었어요.',
    reading:
      '씨앗이 자라 꽃이 피는 꿈은 새로운 생명과 성장의 상징으로 풀이돼요. 손으로 감싼 씨앗은 소중히 품는 마음으로 읽혀요.',
  },
  {
    tag: '합격 응원',
    mood: '설렘',
    content:
      '시험 날 아침에 창문을 여니 금빛 새 세 마리가 책상 위로 내려앉아, 내 연필을 하나씩 물고 다시 하늘로 올라갔어요.',
    reading:
      '새가 무언가를 물고 하늘로 오르는 꿈은 애쓴 일이 높이 올라선다는 상징으로 풀이되곤 해요. 전체적으로 합격 응원의 기운이 느껴지는 꿈이에요.',
    sellerLoginId: 'test_seller',
    messageToBuyer: '좋은 결과 있기를 바라요!',
  },
]

const TEST_MEMBERS = [
  { loginId: 'sample_store', email: 'store@mongsang.test', nickname: '꿈백화점', canLogin: false },
  { loginId: 'test_seller', email: 'seller@mongsang.test', nickname: '꿈파는사람', canLogin: true },
  { loginId: 'test_buyer', email: 'buyer@mongsang.test', nickname: '꿈사는사람', canLogin: true },
]

/** 테스트 계정이 바로 구매해 볼 수 있게 가입 선물에 더해 주는 별빛 */
const TEST_EXTRA_STARLIGHT = 400

/**
 * 비어 있는 목업 DB 상태를 만듭니다.
 * @param {number} now
 * @param {() => number} random
 */
export function createSeedState(now, random) {
  const state = {
    version: 1,
    seq: {},
    sessionMemberId: null,
    guestId: `guest-${Math.floor(random() * 1e9).toString(36)}`,
    members: [],
    wallets: {},
    ledger: [],
    profiles: {},
    emailVerifications: [],
    verificationTokens: [],
    dreams: [],
    bubbles: [],
    purchases: [],
    reviews: [],
    stars: [],
    notes: [],
    attendances: [],
    starCatcherPlays: [],
    classificationUsage: [],
  }

  const nextId = (name) => {
    state.seq[name] = (state.seq[name] ?? 0) + 1
    return state.seq[name]
  }

  TEST_MEMBERS.forEach((member) => {
    const id = nextId('members')
    const salt = `seed${id}`
    state.members.push({
      id,
      loginId: member.loginId,
      email: member.email,
      nickname: member.nickname,
      salt,
      passwordHash: member.canLogin ? mockPasswordHash(TEST_PASSWORD, salt) : null,
      createdAt: now,
      sellerNewsSeenAt: 0,
    })
    state.wallets[id] = member.canLogin ? 100 + TEST_EXTRA_STARLIGHT : 0
    if (member.canLogin) {
      state.ledger.push(
        { id: nextId('ledger'), memberId: id, amount: 100, reason: '가입 선물', at: now },
        {
          id: nextId('ledger'),
          memberId: id,
          amount: TEST_EXTRA_STARLIGHT,
          reason: '목업 테스트 계정 별빛',
          at: now,
        },
      )
    }
  })

  SAMPLE_DREAMS.forEach((sample, index) => {
    const seller = state.members.find(
      (member) => member.loginId === (sample.sellerLoginId ?? 'sample_store'),
    )
    const createdAt = now - (SAMPLE_DREAMS.length - index) * 60_000
    const dreamId = nextId('dreams')
    state.dreams.push({
      id: dreamId,
      memberId: seller.id,
      content: sample.content,
      contentHash: sample.content,
      fortune: 'GOOD',
      tag: sample.tag,
      mood: sample.mood,
      reading: sample.reading,
      status: 'SEALED',
      createdAt,
    })
    state.bubbles.push({
      id: nextId('bubbles'),
      dreamId,
      sellerId: seller.id,
      tag: sample.tag,
      mood: sample.mood,
      messageToBuyer: sample.messageToBuyer ?? '',
      status: 'ON_SALE',
      createdAt,
    })
  })

  return state
}
