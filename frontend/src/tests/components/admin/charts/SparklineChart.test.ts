import { mount } from '@vue/test-utils'
import SparklineChart from '@/components/admin/charts/SparklineChart.vue'

describe('SparklineChart.vue', () => {
  const chartData = [
    { day: 'Mon', claims: 2 },
    { day: 'Tue', claims: 4 },
    { day: 'Wed', claims: 3 },
  ]

  const createWrapper = () =>
    mount(SparklineChart, {
      props: {
        data: chartData,
      },
    })

  it('should mount without crashing', () => {
    const wrapper = createWrapper()
    expect(wrapper.exists()).toBe(true)
  })

  it('renders line and area paths', () => {
    const wrapper = createWrapper()
    expect(wrapper.findAll('path').length).toBeGreaterThanOrEqual(2)
  })

  it('renders day labels', () => {
    const wrapper = createWrapper()
    expect(wrapper.text()).toContain('Mon')
    expect(wrapper.text()).toContain('Tue')
    expect(wrapper.text()).toContain('Wed')
  })
})
