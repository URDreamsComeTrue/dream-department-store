import { describe, expect, it } from 'vitest'
import { compileTemplate } from 'vue/compiler-sfc'
import { phraseTemplateTransform } from '@/utils/phraseTemplateTransform'

function render(template) {
  return compileTemplate({
    source: template,
    filename: 'Test.vue',
    id: 'test',
    compilerOptions: { nodeTransforms: [phraseTemplateTransform], hoistStatic: false },
  }).code
}

describe('phraseTemplateTransform', () => {
  it('정적 문장을 문맥 단위 span.phrase로 나눈다', () => {
    const code = render('<p>꿈을 기록하고, 좋은 기운은 간직하고, 무거운 밤은 내려놓아요.</p>')

    expect(code).toContain('"phrase"')
    expect(code).toContain('꿈을 기록하고,')
    expect(code).toContain('좋은 기운은 간직하고,')
  })

  it('버튼, 입력칸, pbtn 링크 안의 글자는 나누지 않는다', () => {
    const sentence = '꿈을 기록하고, 좋은 기운은 간직하고, 무거운 밤은 내려놓아요.'
    for (const template of [
      `<button>${sentence}</button>`,
      `<textarea>${sentence}</textarea>`,
      `<a class="pbtn ghost">${sentence}</a>`,
      `<nav><span>${sentence}</span></nav>`,
    ]) {
      expect(render(template)).not.toContain('"phrase"')
    }
  })

  it('짧은 글자와 {{ }} 로 넣은 글자는 건드리지 않는다', () => {
    expect(render('<p>꿈 안내인 루나</p>')).not.toContain('"phrase"')
    expect(render('<p>{{ line }}</p>')).not.toContain('"phrase"')
  })
})
