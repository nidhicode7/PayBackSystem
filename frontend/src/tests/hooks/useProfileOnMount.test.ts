/**
 * @author Nidhishaa
 */

// Jest provides describe, it, expect, jest globally
import { useProfileOnMount } from '../../hooks/useProfileOnMount';
import { onMounted } from 'vue';


jest.mock('vue', () => {
  const actual = jest.requireActual('vue');
  return {
    ...actual,
    onMounted: (cb: () => void) => cb(),
  };
});

const mockDispatch = jest.fn();
jest.mock('vuex', () => ({
  useStore: () => ({ dispatch: mockDispatch })
}));

describe('useProfileOnMount', () => {
  let store: any;
  beforeEach(() => {
    mockDispatch.mockClear();
  });

  it('should dispatch auth/fetchProfile on mount', () => {
    useProfileOnMount();
    expect(mockDispatch).toHaveBeenCalledWith('auth/fetchProfile');
  });
});
