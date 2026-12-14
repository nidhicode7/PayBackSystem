/**
 * @author Nidhishaa
 */
import { mount } from '@vue/test-utils'
import HomePage from '@/views/HomePage.vue'

describe('HomePage.vue', () => {
  it('renders all primary landing sections', () => {
    const wrapper = mount(HomePage, {
      global: {
        stubs: {
          DotBackground: { template: '<div data-testid="dot" />' },
          Navbar: { template: '<nav data-testid="navbar" />' },
          HeroSection: { template: '<section data-testid="hero" />' },
          ProductDemo: { template: '<section data-testid="product-demo" />' },
          FeaturesSection: { template: '<section data-testid="features" />' },
          ConversationShowcase: { template: '<section data-testid="conversation" />' },
          ProcessSection: { template: '<section data-testid="process" />' },
          StatsSection: { template: '<section data-testid="stats" />' },
          FAQSection: { template: '<section data-testid="faq" />' },
          CTABanner: { template: '<section data-testid="cta" />' },
          Footer: { template: '<footer data-testid="footer" />' },
        },
      },
    })

    const ids = [
      'dot',
      'navbar',
      'hero',
      'product-demo',
      'features',
      'conversation',
      'process',
      'stats',
      'faq',
      'cta',
      'footer',
    ]

    for (const id of ids) {
      expect(wrapper.find(`[data-testid="${id}"]`).exists()).toBe(true)
    }
  })
})
