/**
 * Tests for ExpenseForm.vue component
 */
import { mount } from '@vue/test-utils'
import ExpenseForm from '@/components/ExpenseForm.vue'

describe('ExpenseForm.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(ExpenseForm)
    expect(wrapper.exists()).toBe(true)
  })

  it('renders form fields', () => {
    const wrapper = mount(ExpenseForm)
    expect(wrapper.text()).toContain('Title')
    expect(wrapper.text()).toContain('Amount')
    expect(wrapper.text()).toContain('Description')
  })
})
