import { auctionRoutes } from '@/api/mock/routes/auctionRoutes'
import { authRoutes } from '@/api/mock/routes/authRoutes'
import { bubbleRoutes } from '@/api/mock/routes/bubbleRoutes'
import { dreamRoutes } from '@/api/mock/routes/dreamRoutes'
import { nightmareRoutes } from '@/api/mock/routes/nightmareRoutes'
import { profileRoutes } from '@/api/mock/routes/profileRoutes'
import { purchaseRoutes } from '@/api/mock/routes/purchaseRoutes'
import { rewardRoutes } from '@/api/mock/routes/rewardRoutes'

// 목업 서버가 대답하는 API 목록입니다. 도메인마다 파일을 나눠서 여기서 모읍니다.
export const mockRoutes = [
  ...authRoutes,
  ...dreamRoutes,
  ...bubbleRoutes,
  ...auctionRoutes,
  ...purchaseRoutes,
  ...profileRoutes,
  ...nightmareRoutes,
  ...rewardRoutes,
]
