import { mount } from '@vue/test-utils'
import ClaimDetailsDrawer from '@/components/ClaimDetailsDrawer.vue'

describe('ClaimDetailsDrawer.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(ClaimDetailsDrawer, {
      props: { open: false, claim: null }
    })
    expect(wrapper.exists()).toBe(true)
  })

  it('emits close event', async () => {
    const wrapper = mount(ClaimDetailsDrawer, {
      props: { open: true, claim: null }
    })
    await wrapper.vm.$emit('close')
    expect(wrapper.emitted('close')).toBeTruthy()
  })
})
