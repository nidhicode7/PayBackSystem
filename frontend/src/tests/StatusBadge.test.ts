import { mount } from '@vue/test-utils'
import StatusBadge from '@/components/StatusBadge.vue'

describe('StatusBadge.vue', () => {
  it.each([
    ['APPROVED', 'Approved'],
    ['PENDING', 'Pending'],
    ['REJECTED', 'Rejected'],
  ])('maps %s to %s label', (status, label) => {
    const wrapper = mount(StatusBadge, { props: { status } })
    expect(wrapper.text()).toContain(label)
  })

  it('falls back to raw status for unknown value', () => {
    const wrapper = mount(StatusBadge, { props: { status: 'ESCALATED' } })
    expect(wrapper.text()).toContain('ESCALATED')
  })
})
