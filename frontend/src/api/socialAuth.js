/*
 * 소셜 로그인 (F04). 백엔드 SocialLoginController가 처리합니다.
 *   1. 버튼을 누르면 브라우저가 /api/auth/oauth2/{provider}/start 로 이동합니다. (fetch가 아니라 페이지 이동)
 *   2. 백엔드가 Google/카카오/네이버 로그인 화면으로 보냅니다.
 *   3. 로그인이 끝나면 백엔드가 세션 쿠키를 만들고 첫 화면(/)으로 돌려보냅니다.
 *      실패하면 /?socialError=이유 로 돌려보내고, 화면이 그 이유를 안내합니다. (useSocialLoginResult)
 */

/** 화면 버튼 순서대로. path는 백엔드 주소에 들어가는 이름입니다. */
export const SOCIAL_PROVIDERS = Object.freeze([
  { path: 'google', label: 'Google', className: 'google' },
  { path: 'kakao', label: '카카오', className: 'kakao' },
  { path: 'naver', label: '네이버', className: 'naver' },
])

/** 백엔드가 돌려보낼 때 붙이는 socialError 값과 안내 문구 */
const SOCIAL_ERROR_MESSAGES = Object.freeze({
  cancelled: '소셜 로그인을 취소했어요.',
  state: '로그인 요청 시간이 지났어요. 다시 시도해 주세요.',
  unavailable: '지금은 이 소셜 로그인을 쓸 수 없어요. 다른 방법으로 로그인해 주세요.',
  failed: '소셜 로그인에 실패했어요. 잠시 후 다시 시도해 주세요.',
})

/** @param {string} providerPath 'google' | 'kakao' | 'naver' */
export function socialLoginStartUrl(providerPath) {
  return `/api/auth/oauth2/${encodeURIComponent(providerPath)}/start`
}

/** @param {unknown} reason 주소의 socialError 값. 모르는 값이면 실패 문구를 씁니다. */
export function socialErrorMessage(reason) {
  return SOCIAL_ERROR_MESSAGES[reason] ?? SOCIAL_ERROR_MESSAGES.failed
}

/**
 * 소셜 로그인 페이지로 이동합니다. 테스트에서는 이 함수를 바꿔 끼웁니다.
 * @param {string} providerPath
 */
export function startSocialLogin(providerPath) {
  window.location.assign(socialLoginStartUrl(providerPath))
}
