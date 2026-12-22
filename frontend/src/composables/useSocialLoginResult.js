import { useRouter } from 'vue-router'
import { socialErrorMessage } from '@/api/socialAuth'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useToastStore } from '@/stores/toast'

/**
 * 소셜 로그인이 실패해서 /?socialError=이유 로 돌아왔을 때, 로그인 창을 다시 열고 이유를 알려 줍니다.
 * 같은 안내가 새로고침마다 뜨지 않도록 주소에서 socialError를 지웁니다.
 * App.vue의 setup에서 한 번 부르고, 돌려받은 함수를 onMounted에서 실행합니다.
 */
export function useSocialLoginResult() {
  const router = useRouter()
  const authDialog = useAuthDialogStore()
  const toast = useToastStore()

  return async function showSocialLoginResult() {
    await router.isReady()
    const { socialError, ...rest } = router.currentRoute.value.query
    if (socialError === undefined) return
    authDialog.open('login')
    toast.show(socialErrorMessage(socialError))
    await router.replace({ query: rest })
  }
}
