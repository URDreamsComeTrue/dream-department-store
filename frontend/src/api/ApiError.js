/**
 * 서버(또는 목업 서버)가 돌려준 오류입니다. 백엔드 GlobalExceptionHandler 응답 형식
 * `{ "code": "B002", "message": "별빛이 부족합니다." }`과 HTTP 상태를 함께 담습니다.
 */
export class ApiError extends Error {
  /**
   * @param {number} status HTTP 상태 (401, 409, 422 ...)
   * @param {string} code 오류 코드
   * @param {string} message 화면에 보여 줄 수 있는 한국어 안내
   */
  constructor(status, code, message) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

/**
 * 화면에 보여 줄 오류 문구를 고릅니다. 서버 문구가 없으면 기본 문구를 씁니다.
 * @param {unknown} error
 * @param {string} fallback
 */
export function errorMessage(error, fallback = '잠시 후 다시 시도해 주세요.') {
  if (error instanceof ApiError && error.message) {
    return error.message
  }
  return fallback
}
