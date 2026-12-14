/**
 * Tests for ClaimsTable.vue component
 */
import { mount } from '@vue/test-utils'
import ClaimsTable from '@/components/ClaimsTable.vue'

describe('ClaimsTable.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(ClaimsTable)
    expect(wrapper.exists()).toBe(true)
  })

  it('renders table header', () => {
    const wrapper = mount(ClaimsTable)
    expect(wrapper.text()).toContain('My Claims')
    expect(wrapper.text()).toContain('Title')
    expect(wrapper.text()).toContain('Amount')
  })
})
