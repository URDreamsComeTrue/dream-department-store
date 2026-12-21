import { splitPhrases } from './phraseSplitter.js'

/*
 * 시안은 화면 전체의 한국어 문장을 "문맥 단위"로 묶어(.ph) 어절 중간에서 어색하게 줄이 바뀌지 않게 합니다.
 * Vue는 화면 글자를 직접 바꾸면 다음 갱신 때 꼬이기 때문에, 같은 일을 템플릿을 컴파일할 때 합니다.
 * 템플릿에 직접 적은 글자(정적 텍스트)만 <span class="phrase">로 나누고,
 * {{ }} 로 넣는 글자는 필요한 곳에서 <PhraseText :text="..." /> 를 씁니다.
 */

// Vue 컴파일러 AST의 노드 종류 번호 (@vue/compiler-core NodeTypes)
const ELEMENT = 1
const TEXT = 2
const ATTRIBUTE = 6

/** 이 태그 안의 글자는 나누지 않습니다. (입력칸, 버튼, 메뉴, 그림) */
const SKIP_TAGS = new Set([
  'script',
  'style',
  'textarea',
  'input',
  'select',
  'option',
  'button',
  'svg',
  'canvas',
  'nav',
  'time',
])
/** 이 class가 붙은 요소 안의 글자는 나누지 않습니다. (버튼 모양 링크, 태그, 지갑, 로고 등 한 줄로 두는 곳) */
const SKIP_CLASSES = [
  'pbtn',
  'chip',
  'tag',
  'wallet',
  'profile-btn',
  'logo',
  'flying-note',
  'calendar-grid',
  'phrase',
]

function staticClasses(node) {
  const attr = node.props.find((prop) => prop.type === ATTRIBUTE && prop.name === 'class')
  return attr?.value ? attr.value.content.split(/\s+/) : []
}

function shouldSkip(node) {
  if (SKIP_TAGS.has(node.tag)) return true
  const classes = staticClasses(node)
  return SKIP_CLASSES.some((name) => classes.includes(name))
}

function phraseElement(text, loc) {
  return {
    type: ELEMENT,
    ns: 0,
    tag: 'span',
    tagType: 0,
    props: [
      {
        type: ATTRIBUTE,
        name: 'class',
        nameLoc: loc,
        value: { type: TEXT, content: 'phrase', loc },
        loc,
      },
    ],
    children: [{ type: TEXT, content: text, loc }],
    isSelfClosing: false,
    codegenNode: undefined,
    loc,
  }
}

/**
 * @vitejs/plugin-vue 의 template.compilerOptions.nodeTransforms 에 넣는 변환입니다.
 * 요소에 들어갈 때 바로 아래 정적 텍스트를 문맥 단위 조각으로 바꿉니다. 바뀐 span도 이어서 정상 컴파일됩니다.
 * @param {any} node
 * @param {any} context
 */
export function phraseTemplateTransform(node, context) {
  if (node.type !== ELEMENT) return
  const parent = context.parent
  if ((parent && parent.phraseSkip) || shouldSkip(node)) {
    node.phraseSkip = true
    return
  }
  const children = []
  let changed = false
  for (const child of node.children) {
    if (child.type !== TEXT) {
      children.push(child)
      continue
    }
    const segments = splitPhrases(child.content)
    if (!segments.some((segment) => segment.phrase)) {
      children.push(child)
      continue
    }
    changed = true
    for (const segment of segments) {
      children.push(
        segment.phrase
          ? phraseElement(segment.text, child.loc)
          : { type: TEXT, content: segment.text, loc: child.loc },
      )
    }
  }
  if (changed) node.children = children
}
