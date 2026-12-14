import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import AnimatedCounter from '@/components/admin/dashboard/AnimatedCounter.vue'

describe('AnimatedCounter.vue', () => {
  let rafQueue: FrameRequestCallback[] = []

  const runNextFrame = (timestamp: number) => {
    const callback = rafQueue.shift()
    if (callback) callback(timestamp)
  }

  beforeEach(() => {
    rafQueue = []
    jest.spyOn(window, 'requestAnimationFrame').mockImplementation((cb: FrameRequestCallback) => {
      rafQueue.push(cb)
      return rafQueue.length
    })
    jest.spyOn(window, 'cancelAnimationFrame').mockImplementation(() => undefined)
    jest.spyOn(performance, 'now').mockReturnValue(0)
  })

  afterEach(() => {
    jest.restoreAllMocks()
  })

  it('renders formatted integer with prefix and suffix', async () => {
    const wrapper = mount(AnimatedCounter, {
      props: { value: 1234, prefix: '₹', suffix: ' INR', duration: 100 },
    })

    runNextFrame(0)
    await nextTick()
    runNextFrame(100)
    await nextTick()

    expect(wrapper.text()).toContain('₹1,234 INR')
  })

  it('renders decimal value when decimals is provided', async () => {
    const wrapper = mount(AnimatedCounter, {
      props: { value: 99.5, decimals: 2, duration: 100 },
    })

    runNextFrame(0)
    await nextTick()
    runNextFrame(100)
    await nextTick()

    expect(wrapper.text()).toBe('99.50')
  })

  it('animates again when value prop changes', async () => {
    const wrapper = mount(AnimatedCounter, {
      props: { value: 10, duration: 100 },
    })

    runNextFrame(0)
    await nextTick()
    runNextFrame(100)
    await nextTick()
    expect(wrapper.text()).toBe('10')

    await wrapper.setProps({ value: 20 })
    runNextFrame(100)
    await nextTick()
    runNextFrame(200)
    await nextTick()

    expect(wrapper.text()).toBe('20')
  })
})
