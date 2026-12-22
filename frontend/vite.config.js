import process from 'node:process'
import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import { phraseTemplateTransform } from './src/utils/phraseTemplateTransform.js'

/*
 * 개발 서버(npm run dev, http://localhost:5173)로 들어온 /api 요청을 백엔드(http://localhost:8080)로 넘깁니다.
 * 브라우저 입장에서는 화면과 API가 같은 주소(localhost:5173)라서
 *   - 로그인 세션 쿠키가 별도 CORS 설정 없이 그대로 오가고
 *   - 소셜 로그인 콜백(http://localhost:5173/api/auth/oauth2/{provider}/callback)이 백엔드에 닿습니다.
 * Host 헤더는 바꾸지 않습니다(changeOrigin: false). 백엔드가 만든 쿠키와 리다이렉트가 5173 기준으로 남게 하기 위해서입니다.
 * 백엔드 주소를 바꾸려면 MONGSANG_API_TARGET 환경 변수를 줍니다. (예: MONGSANG_API_TARGET=http://localhost:9090 npm run dev)
 */
export const API_PROXY_TARGET = process.env.MONGSANG_API_TARGET || 'http://localhost:8080'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    // 템플릿에 적은 한국어 문장을 문맥 단위로 묶어 줄바꿈합니다. (src/utils/phraseTemplateTransform.js)
    vue({ template: { compilerOptions: { nodeTransforms: [phraseTemplateTransform] } } }),
    vueDevTools(),
  ],
  server: {
    proxy: {
      '/api': {
        target: API_PROXY_TARGET,
        changeOrigin: false,
      },
    },
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
})
