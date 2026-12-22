import { describe, expect, it } from 'vitest'
import { API_MODE, isMockApi } from '@/api/apiMode'

describe('apiMode', () => {
  it('--mode mock이 아니면(여기서는 test) 실제 백엔드를 쓴다', () => {
    expect(import.meta.env.MODE).toBe('test')
    expect(isMockApi).toBe(false)
    expect(API_MODE).toBe('server')
  })
})
