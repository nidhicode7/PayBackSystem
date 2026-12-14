import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import { useRouter } from 'vue-router'
import AppSidebar from '@/components/AppSidebar.vue'

type RouterMock = { push: jest.Mock }
const getRouterMock = (): RouterMock => useRouter() as unknown as RouterMock

describe('AppSidebar.vue', () => {
  beforeEach(() => {
    getRouterMock().push.mockClear()
  })

  it('shows labels in expanded mode and hides labels when collapsed', async () => {
    const wrapper = mount(AppSidebar, {
      props: { currentView: 'HOME', isCollapsed: false },
    })

    const expandedLabels = wrapper.findAll('nav span').map((node) => node.text())
    expect(expandedLabels).toContain('Dashboard')
    expect(expandedLabels).toContain('Expenses')

    await wrapper.setProps({ isCollapsed: true })
    await nextTick()

    const collapsedLabels = wrapper
      .findAll('nav span')
      .map((node) => node.text().trim())
      .filter(Boolean)
    expect(collapsedLabels).not.toContain('Dashboard')
    expect(collapsedLabels).not.toContain('Expenses')
  })

  it('navigates to route when a nav item is clicked', async () => {
    const wrapper = mount(AppSidebar, {
      props: { currentView: 'HOME', isCollapsed: false },
    })

    const router = getRouterMock()
    const expensesButton = wrapper.findAll('button').find((button) => button.text().includes('Expenses'))

    expect(expensesButton).toBeTruthy()
    await expensesButton!.trigger('click')

    expect(router.push).toHaveBeenCalledWith({ name: 'DashboardExpenses' })
  })
})
