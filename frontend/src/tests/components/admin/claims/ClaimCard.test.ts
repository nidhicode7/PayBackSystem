import { mount } from '@vue/test-utils'
import ClaimCard from '@/components/admin/claims/ClaimCard.vue'

describe('ClaimCard.vue', () => {
  const baseClaim = {
    id: 'c-1',
    employeeId: 'e-1',
    employeeName: 'Alex Doe',
    employeeAvatar: 'https://example.com/avatar.png',
    employeeEmail: 'alex@example.com',
    title: 'Taxi reimbursement',
    description: 'Airport to office',
    category: 'travel',
    amount: 42,
    currency: 'USD',
    status: 'pending',
    submittedAt: '2026-01-10T10:00:00.000Z',
    receiptUrl: '/receipts/1',
  } as const

  const createWrapper = () =>
    mount(ClaimCard, {
      props: {
        claim: baseClaim,
        showBulkSelection: true,
        isBulkSelectable: true,
        isBulkSelected: false,
      },
    })

  it('should mount without crashing', () => {
    const wrapper = createWrapper()
    expect(wrapper.exists()).toBe(true)
  })

  it('renders claim summary details', () => {
    const wrapper = createWrapper()
    expect(wrapper.text()).toContain('Taxi reimbursement')
    expect(wrapper.text()).toContain('Alex Doe')
    expect(wrapper.text()).toContain('Pending')
  })

  it('emits select and conversation actions', async () => {
    const wrapper = createWrapper()

    await wrapper.trigger('click')
    expect(wrapper.emitted('select')).toBeTruthy()

    await wrapper.find('button[type="button"]').trigger('click')
    expect(wrapper.emitted('conversation')).toBeTruthy()
  })
})
