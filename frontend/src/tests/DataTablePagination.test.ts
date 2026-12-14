import { mount } from '@vue/test-utils'
import DataTablePagination from '@/components/DataTablePagination.vue'

describe('DataTablePagination.vue', () => {
  const mountPagination = (currentPage = 1) =>
    mount(DataTablePagination, {
      props: { currentPage, totalPages: 3, totalItems: 30, itemsPerPage: 10 },
    })

  it('shows current result range based on page', () => {
    const wrapper = mountPagination(2)

    expect(wrapper.text()).toContain('Showing')
    expect(wrapper.text()).toContain('11')
    expect(wrapper.text()).toContain('20')
    expect(wrapper.text()).toContain('30')
  })

  it('emits selected page when numbered button is clicked', async () => {
    const wrapper = mountPagination(1)
    const pageTwoButton = wrapper.findAll('button').find((button) => button.text() === '2')

    expect(pageTwoButton).toBeTruthy()
    await pageTwoButton!.trigger('click')

    expect(wrapper.emitted('page-change')?.[0]).toEqual([2])
  })

  it('emits next page on next button click', async () => {
    const wrapper = mount(DataTablePagination, {
      props: { currentPage: 1, totalPages: 3, totalItems: 30, itemsPerPage: 10 },
    })

    const buttons = wrapper.findAll('button')
    await buttons[buttons.length - 1].trigger('click')

    expect(wrapper.emitted('page-change')?.[0]).toEqual([2])
  })
})
