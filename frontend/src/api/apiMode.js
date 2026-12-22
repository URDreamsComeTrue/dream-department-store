/*
 * 화면이 어느 서버와 이야기할지 정합니다.
 *   - 'server': 실제 백엔드(/api). npm run dev, npm run build 의 기본값입니다.
 *   - 'mock'  : 브라우저 안 목업 서버(api/mock). 백엔드 없이 화면을 보거나 시연할 때 씁니다.
 *               npm run dev:mock 처럼 Vite를 --mode mock 으로 켜면 이 값이 됩니다.
 *
 * 빌드할 때 import.meta.env.MODE가 글자 그대로 바뀌어서 isMockApi는 true/false 상수가 됩니다.
 * 그래서 실제 서버용 빌드에서는 목업 서버를 불러오는 코드가 빠집니다.
 */
export const isMockApi = import.meta.env.MODE === 'mock'

/** @type {'server' | 'mock'} */
export const API_MODE = isMockApi ? 'mock' : 'server'
