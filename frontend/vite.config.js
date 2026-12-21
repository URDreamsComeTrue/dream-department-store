import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import { phraseTemplateTransform } from './src/utils/phraseTemplateTransform.js'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    // 템플릿에 적은 한국어 문장을 문맥 단위로 묶어 줄바꿈합니다. (src/utils/phraseTemplateTransform.js)
    vue({ template: { compilerOptions: { nodeTransforms: [phraseTemplateTransform] } } }),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
})
