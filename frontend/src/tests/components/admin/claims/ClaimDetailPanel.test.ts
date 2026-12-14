import { mount } from '@vue/test-utils'
import ClaimDetailPanel from '@/components/admin/claims/ClaimDetailPanel.vue'
import type { Claim } from '@/data/types'

const claimFixture: Claim = {
  id: 'claim-1',
  employeeId: 'emp-1',
  employeeName: 'Alice Employee',
  employeeAvatar: 'https://example.com/avatar.png',
  employeeEmail: 'alice@example.com',
  title: 'Taxi reimbursement',
  description: 'Airport to office',
  category: 'travel',
  amount: 950,
  currency: 'INR',
  status: 'pending',
  submittedAt: '2026-02-10T12:00:00Z',
  receiptUrl: '',
}

const mountPanel = () =>
  mount(ClaimDetailPanel, {
    props: { claim: claimFixture },
    global: {
      stubs: {
        teleport: true,
      },
    },
  })

describe('ClaimDetailPanel.vue', () => {
  it('renders claim details for the selected claim', () => {
    const wrapper = mountPanel()

    expect(wrapper.text()).toContain('Taxi reimbursement')
    expect(wrapper.text()).toContain('Alice Employee')
    expect(wrapper.text()).toContain('Airport to office')
    expect(wrapper.text()).toContain('Travel')
  })

  it('emits action payload when approving with note', async () => {
    const wrapper = mountPanel()

    await wrapper.get('textarea').setValue('Reviewed and approved')
    const approveButton = wrapper
      .findAll('button')
      .find((button) => button.text().includes('Approve'))

    expect(approveButton).toBeTruthy()
    await approveButton!.trigger('click')

    expect(wrapper.emitted('action')).toBeTruthy()
    expect(wrapper.emitted('action')?.[0]).toEqual([
      {
        claimId: 'claim-1',
        status: 'approved',
        note: 'Reviewed and approved',
      },
    ])
  })

  it('emits navigation and close events from keyboard interactions', async () => {
    const wrapper = mountPanel()

    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight' }))
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }))

    expect(wrapper.emitted('navigate')?.[0]).toEqual(['next'])
    expect(wrapper.emitted('close')).toBeTruthy()
  })
})
