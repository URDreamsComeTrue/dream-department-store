import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import ConstellationShape from '@/components/ConstellationShape.vue'
import { tagColor } from '@/constants/bubbleTags'

const BOX = { x: 0, y: 0, w: 74, h: 48 }

function mountShape(props) {
  return mount(ConstellationShape, { props: { box: BOX, ...props } })
}

describe('ConstellationShape', () => {
  it.each(['인연', '태몽'])('%s 별은 떠오를 때부터 별자리 색 십자 모양이다', (tag) => {
    const wrapper = mountShape({ tag, lit: 2, newStarIndex: 1 })

    const rising = wrapper.findAll('.new-star')
    expect(rising).toHaveLength(1)
    const fills = rising[0].findAll('rect').map((rect) => rect.attributes('fill'))
    expect(fills).toEqual([tagColor(tag), tagColor(tag), '#fff'])
  })

  it('새 별이 없으면 떠오르는 별도 없다', () => {
    const wrapper = mountShape({ tag: '인연', lit: 2 })

    expect(wrapper.findAll('.lit-star')).toHaveLength(2)
    expect(wrapper.find('.new-star').exists()).toBe(false)
  })
})
