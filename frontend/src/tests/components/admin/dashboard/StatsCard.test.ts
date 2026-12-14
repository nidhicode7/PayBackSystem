import { mount } from '@vue/test-utils'
import StatsCard from '@/components/admin/dashboard/StatsCard.vue'
import AnimatedCounter from '@/components/admin/dashboard/AnimatedCounter.vue'

describe('StatsCard.vue', () => {
  it('renders label and passes value props to AnimatedCounter', () => {
    const wrapper = mount(StatsCard, {
      props: {
        label: 'Total Amount',
        value: 45000,
        prefix: '₹',
      },
      slots: {
        icon: '<span data-testid="icon">icon</span>',
      },
    })

    expect(wrapper.text()).toContain('Total Amount')
    expect(wrapper.find('[data-testid="icon"]').exists()).toBe(true)

    const counter = wrapper.getComponent(AnimatedCounter)
    expect(counter.props('value')).toBe(45000)
    expect(counter.props('prefix')).toBe('₹')
  })

  it('applies warning accent classes when accent is warning', () => {
    const wrapper = mount(StatsCard, {
      props: {
        label: 'Pending',
        value: 12,
        accent: 'warning',
      },
    })

    expect(wrapper.classes().join(' ')).toContain('from-warning/10')
  })
})
