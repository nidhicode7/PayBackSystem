import { mount } from '@vue/test-utils'
import ClaimsFilterPanel from '@/components/ClaimsFilterPanel.vue'

describe('ClaimsFilterPanel.vue', () => {
  const defaultFilters = {
    status: 'all',
    expenseType: 'all',
    dateRange: { start: null, end: null },
    minAmount: '',
    maxAmount: ''
  }

  it('mounts successfully', () => {
    const wrapper = mount(ClaimsFilterPanel, {
      props: { filters: defaultFilters }
    })

    expect(wrapper.exists()).toBe(true)
  })

  it('emits update:filters when apply is called', () => {
    const wrapper = mount(ClaimsFilterPanel, {
      props: { filters: defaultFilters }
    })

    ;(wrapper.vm as any).apply()

    const emitted = wrapper.emitted('update:filters')
    expect(emitted).toBeTruthy()
  })
})
