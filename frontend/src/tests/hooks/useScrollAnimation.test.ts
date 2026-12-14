import { defineComponent, nextTick } from 'vue'
import { mount } from '@vue/test-utils'
import { useScrollAnimation } from '../../hooks/useScrollAnimation'

class IntersectionObserverMock {
  static instances: IntersectionObserverMock[] = []

  callback: IntersectionObserverCallback
  observe = jest.fn()
  unobserve = jest.fn()
  disconnect = jest.fn()

  constructor(cb: IntersectionObserverCallback) {
    this.callback = cb
    IntersectionObserverMock.instances.push(this)
  }
}

describe('useScrollAnimation', () => {
  beforeEach(() => {
    IntersectionObserverMock.instances = []
    ;(globalThis as any).IntersectionObserver = IntersectionObserverMock
  })

  it('marks element visible when observer receives an intersecting entry', async () => {
    const Harness = defineComponent({
      setup() {
        const { target, isVisible } = useScrollAnimation(0.2)
        return { target, isVisible }
      },
      template: '<div><div id="watched" ref="target" /><span id="state">{{ isVisible }}</span></div>',
    })

    const wrapper = mount(Harness)
    const observer = IntersectionObserverMock.instances[0]

    expect(observer).toBeDefined()
    expect(observer.observe).toHaveBeenCalled()

    const watchedEl = wrapper.get('#watched').element
    observer.callback(
      [
        {
          isIntersecting: true,
          target: watchedEl,
        } as IntersectionObserverEntry,
      ],
      observer as unknown as IntersectionObserver,
    )

    await nextTick()

    expect(wrapper.get('#state').text()).toBe('true')
    expect(observer.unobserve).toHaveBeenCalledWith(watchedEl)
  })

  it('disconnects observer on unmount', () => {
    const Harness = defineComponent({
      setup() {
        const { target } = useScrollAnimation()
        return { target }
      },
      template: '<div ref="target" />',
    })

    const wrapper = mount(Harness)
    const observer = IntersectionObserverMock.instances[0]

    wrapper.unmount()

    expect(observer.disconnect).toHaveBeenCalled()
  })
})
