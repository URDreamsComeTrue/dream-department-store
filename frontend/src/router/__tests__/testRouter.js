import { createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'

// 테스트마다 새 라우터를 만들어서 테스트끼리 이동 기록이 섞이지 않게 합니다.
export function createTestRouter() {
  return createRouter({ history: createMemoryHistory(), routes })
}
