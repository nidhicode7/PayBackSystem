/**
 * @author Nidhishaa
 */

import { getAccessToken, setAccessToken, clearAccessToken } from '../../lib/authToken';

describe('authToken', () => {
  beforeEach(() => {
    sessionStorage.clear();
  });

  it('should set and get access token', () => {
    setAccessToken('abc123');
    expect(getAccessToken()).toBe('abc123');
  });

  it('should clear access token', () => {
    setAccessToken('abc123');
    clearAccessToken();
    expect(getAccessToken()).toBeNull();
  });
});
