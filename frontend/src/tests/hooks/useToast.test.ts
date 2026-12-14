// src/tests/hooks/useToast.test.ts
import { ref } from 'vue'
import { mount } from '@vue/test-utils'
import { useToast } from '../../hooks/useToast'

// Tell TS about vue-sonner (no red underlines)
jest.mock('vue-sonner', () => {
  const toastMock: any = jest.fn();
  toastMock.dismiss = jest.fn();
  return {
    toast: toastMock,
    dismiss: toastMock.dismiss,
  };
});

describe('useToast', () => {
  it('should expose toast and dismiss functions', () => {
    const { toast, dismiss } = useToast()

    expect(typeof toast).toBe('function')
    expect(typeof dismiss).toBe('function')

    // Call the functions to ensure they call vue-sonner
    toast({ title: 'Hello' })
    dismiss()

    const sonner = require('vue-sonner')
    expect(sonner.toast).toHaveBeenCalledWith('Hello', expect.any(Object))
    expect(sonner.dismiss).toHaveBeenCalled()
  })
    it('should be defined', () => {
      expect(useToast).toBeDefined();
    });
    // Add more tests for toast logic
})
