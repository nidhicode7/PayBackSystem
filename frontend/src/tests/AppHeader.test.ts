/**
 * @author Nidhishaa
 */

import { mount } from '@vue/test-utils'
import { useRouter } from 'vue-router'
import { useStore } from 'vuex'
import AppHeader from '@/components/AppHeader.vue'

type RouterMock = { push: jest.Mock }
type StoreMock = { dispatch: jest.Mock }

const getRouterMock = (): RouterMock => useRouter() as unknown as RouterMock
const getStoreMock = (): StoreMock => useStore() as unknown as StoreMock

describe('AppHeader.vue', () => {
  beforeEach(() => {
    jest.useFakeTimers()
    getRouterMock().push.mockClear()
    getStoreMock().dispatch.mockClear()
  })

  afterEach(() => {
    jest.useRealTimers()
  })

  it('renders brand and user initials from store profile', () => {
    const wrapper = mount(AppHeader, {
      props: { currentView: 'HOME' },
    })

    expect(wrapper.text()).toContain('DicePay')
    expect(wrapper.text()).toContain('TU')
  })

  it('navigates to Home when brand logo is clicked', async () => {
    const wrapper = mount(AppHeader, {
      props: { currentView: 'HOME' },
    })

    const router = getRouterMock()
    await wrapper.get('.cursor-pointer').trigger('click')

    expect(router.push).toHaveBeenCalledWith({ name: 'Home' })
  })

  it('dispatches logout and redirects to Login', async () => {
    const wrapper = mount(AppHeader, {
      props: { currentView: 'HOME' },
    })

    const store = getStoreMock()
    const router = getRouterMock()

    const avatarButton = wrapper.findAll('button').find((button) => button.text().includes('TU'))
    expect(avatarButton).toBeTruthy()
    await avatarButton!.trigger('click')

    const logoutButton = wrapper.findAll('button').find((button) => button.text().includes('Logout'))
    expect(logoutButton).toBeTruthy()
    await logoutButton!.trigger('click')

    expect(store.dispatch).toHaveBeenCalledWith('auth/logout')

    jest.advanceTimersByTime(100)
    expect(router.push).toHaveBeenCalledWith({ name: 'Login' })
  })
})
