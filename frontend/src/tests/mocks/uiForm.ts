/**
 * Mock implementations of form components for testing purposes
 */
import { defineComponent, h } from 'vue'

const createPrimitive = (name: string) =>
  defineComponent({
    name,
    inheritAttrs: false,
    setup(_props, { attrs, slots }) {
      return () => h('div', attrs, slots.default?.())
    },
  })

export const Form = createPrimitive('Form')
export const FormField = defineComponent({
  name: 'FormField',
  inheritAttrs: false,
  setup(_props, { attrs, slots }) {
    return () =>
      h(
        'div',
        attrs,
        slots.default?.({
          field: {
            name: '',
            value: '',
            onInput: () => {},
            onBlur: () => {},
            onChange: () => {},
          },
          errorMessage: undefined,
        }),
      )
  },
})
export const FormItem = createPrimitive('FormItem')
export const FormLabel = createPrimitive('FormLabel')
export const FormControl = createPrimitive('FormControl')
export const FormDescription = createPrimitive('FormDescription')
export const FormMessage = createPrimitive('FormMessage')

export const FormFieldArray = createPrimitive('FormFieldArray')
