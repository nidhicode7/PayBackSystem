import { mount } from '@vue/test-utils'
import AdminClaimsFilterPanel from '@/components/admin/claims/AdminClaimsFilterPanel.vue'

describe('AdminClaimsFilterPanel.vue', () => {
  const baseFilters = {
    status: 'all',
    expenseType: 'all',
    minAmount: '',
    maxAmount: '',
    startDate: '',
    endDate: '',
  }

  it('emits apply with updated filters for valid values', async () => {
    const wrapper = mount(AdminClaimsFilterPanel, {
      props: { filters: baseFilters },
    })

    const [categorySelect] = wrapper.findAll('select')
    const numberInputs = wrapper.findAll('input[type="number"]')

    await categorySelect.setValue('TRAVEL')
    await numberInputs[0].setValue('100')
    await numberInputs[1].setValue('500')

    const applyButton = wrapper.findAll('button').find((button) => button.text().includes('Apply Filters'))
    expect(applyButton).toBeTruthy()
    await applyButton!.trigger('click')

    expect(wrapper.emitted('apply')).toBeTruthy()
    expect(wrapper.emitted('apply')?.[0]).toEqual([
      {
        status: 'all',
        expenseType: 'TRAVEL',
        minAmount: 100,
        maxAmount: 500,
        startDate: '',
        endDate: '',
      },
    ])
  })

  it('shows validation error and blocks apply when minAmount > maxAmount', async () => {
    const wrapper = mount(AdminClaimsFilterPanel, {
      props: { filters: baseFilters },
    })

    const numberInputs = wrapper.findAll('input[type="number"]')
    await numberInputs[0].setValue('1000')
    await numberInputs[1].setValue('100')

    const applyButton = wrapper.findAll('button').find((button) => button.text().includes('Apply Filters'))
    await applyButton!.trigger('click')

    expect(wrapper.text()).toContain('Minimum should be less than or equal to maximum.')
    expect(wrapper.emitted('apply')).toBeFalsy()
  })

  it('resets local values and emits reset event', async () => {
    const wrapper = mount(AdminClaimsFilterPanel, {
      props: {
        filters: {
          ...baseFilters,
          expenseType: 'MEALS',
          minAmount: '20',
          maxAmount: '70',
        },
      },
    })

    const resetButton = wrapper.findAll('button').find((button) => button.text().includes('Reset'))
    expect(resetButton).toBeTruthy()
    await resetButton!.trigger('click')

    const [categorySelect] = wrapper.findAll('select')
    const numberInputs = wrapper.findAll('input[type="number"]')

    expect((categorySelect.element as HTMLSelectElement).value).toBe('all')
    expect((numberInputs[0].element as HTMLInputElement).value).toBe('')
    expect((numberInputs[1].element as HTMLInputElement).value).toBe('')
    expect(wrapper.emitted('reset')).toBeTruthy()
  })
})
