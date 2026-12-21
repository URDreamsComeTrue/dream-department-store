import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'

// 화면 이름은 docs/glossary.md의 영문 용어를 따릅니다.
// 아직 만들지 않은 화면은 ComingSoonView로 열어 두고, 만들 때 component만 바꿉니다.
// meta.requiresAuth가 true인 화면은 비로그인이면 App.vue가 잠금 화면(AuthGate)을 대신 보여 줍니다.
const ComingSoonView = () => import('@/views/ComingSoonView.vue')

export const routes = [
  { path: '/', name: 'home', component: HomeView },
  {
    path: '/dream',
    name: 'dream-reception',
    component: () => import('@/views/DreamReceptionView.vue'),
    meta: { title: '오늘의 꿈' },
  },
  {
    path: '/shop',
    name: 'bubble-showcase',
    component: () => import('@/views/BubbleShowcaseView.vue'),
    meta: { title: '방울 진열장' },
  },
  {
    path: '/fire',
    name: 'fireplace',
    component: () => import('@/views/FireplaceView.vue'),
    meta: { title: '꿈 벽난로' },
  },
  { path: '/special', name: 'auction', component: ComingSoonView, meta: { title: '특별관' } },
  {
    path: '/my',
    name: 'my-page',
    component: () => import('@/views/MyPageView.vue'),
    meta: { title: '마이페이지', requiresAuth: true },
  },
  {
    path: '/starlight',
    name: 'starlight-book',
    component: () => import('@/views/StarlightBookView.vue'),
    meta: { title: '별빛 수첩', requiresAuth: true },
  },
  { path: '/:pathMatch(.*)*', redirect: { name: 'home' } },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

export default router
