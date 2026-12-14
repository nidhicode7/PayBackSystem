import { mount } from '@vue/test-utils'
import StatusFilter from '@/components/admin/claims/StatusFilter.vue'

describe('StatusFilter.vue', () => {
  const createWrapper = () =>
    mount(StatusFilter, {
      props: {
        modelValue: 'pending',
        counts: {
          total: 7,
          pending: 2,
          approved: 3,
          rejected: 1,
          request_for_reopening: 1,
        },
      },
    })

  it('should mount without crashing', () => {
    const wrapper = createWrapper()
    expect(wrapper.exists()).toBe(true)
  })

  it('shows total count for all filter', () => {
    const wrapper = createWrapper()
    expect(wrapper.text()).toContain('All')
    expect(wrapper.text()).toContain('7')
  })

  it('emits update when another filter is selected', async () => {
    const wrapper = createWrapper()
    const approved = wrapper.findAll('button').find((b) => b.text().includes('Approved'))

    expect(approved).toBeDefined()
    await approved!.trigger('click')

    expect(wrapper.emitted('update:modelValue')).toBeTruthy()
    expect(wrapper.emitted('update:modelValue')![0]).toEqual(['approved'])
  })
})
