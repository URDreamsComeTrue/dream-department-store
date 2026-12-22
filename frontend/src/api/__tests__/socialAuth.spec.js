import { describe, expect, it } from 'vitest'
import { SOCIAL_PROVIDERS, socialErrorMessage, socialLoginStartUrl } from '@/api/socialAuth'

describe('socialAuth', () => {
  it('Google, 카카오, 네이버 순서로 버튼을 만든다', () => {
    expect(SOCIAL_PROVIDERS.map((item) => item.path)).toEqual(['google', 'kakao', 'naver'])
  })

  it('백엔드 소셜 로그인 시작 주소를 만든다', () => {
    expect(socialLoginStartUrl('kakao')).toBe('/api/auth/oauth2/kakao/start')
  })

  it('돌아온 이유마다 안내 문구가 있다', () => {
    expect(socialErrorMessage('cancelled')).toBe('소셜 로그인을 취소했어요.')
    expect(socialErrorMessage('state')).toContain('다시 시도')
    expect(socialErrorMessage('unavailable')).toContain('쓸 수 없어요')
  })

  it('모르는 이유는 실패 문구로 안내한다', () => {
    expect(socialErrorMessage('something-new')).toBe(socialErrorMessage('failed'))
    expect(socialErrorMessage(undefined)).toBe(socialErrorMessage('failed'))
  })
})
