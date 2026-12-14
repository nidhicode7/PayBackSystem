import { mount } from '@vue/test-utils'
import { useRoute } from 'vue-router'
import Dashboard from '@/views/Dashboard.vue'

describe('Dashboard.vue', () => {
  const mountDashboard = () =>
    mount(Dashboard, {
      global: {
        stubs: {
          AppSidebar: {
            props: ['currentView', 'isCollapsed'],
            template: '<button data-testid="sidebar" @click="$emit(\'toggleCollapse\')">{{ currentView }}|{{ isCollapsed }}</button>',
          },
          AppHeader: {
            props: ['currentView'],
            template: '<div data-testid="header">{{ currentView }}</div>',
          },
          RouterView: true,
        },
      },
    })

  it('maps current route name to the expected dashboard view', () => {
    const route = useRoute() as { name: string }
    route.name = 'DashboardClaims'

    const wrapper = mountDashboard()

    expect(wrapper.get('[data-testid="sidebar"]').text()).toContain('CLAIMS')
    expect(wrapper.get('[data-testid="header"]').text()).toBe('CLAIMS')
  })

  it('toggles sidebar collapse when sidebar emits toggle event', async () => {
    const route = useRoute() as { name: string }
    route.name = 'Dashboard'

    const wrapper = mountDashboard()

    expect(wrapper.get('[data-testid="sidebar"]').text()).toContain('HOME|false')

    await wrapper.get('[data-testid="sidebar"]').trigger('click')

    expect(wrapper.get('[data-testid="sidebar"]').text()).toContain('HOME|true')
  })
})
