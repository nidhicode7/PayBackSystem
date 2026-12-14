
import { buildApiUrl, getAuthHeaders } from '../../lib/api';

describe('buildApiUrl', () => {
  it('should build full URL with base', () => {
    expect(buildApiUrl('/foo')).toMatch(/\/foo$/);
  });
  // Skipping import.meta.env test as it's not supported in Jest
});

describe('getAuthHeaders', () => {
  beforeEach(() => {
    sessionStorage.clear();
    localStorage.clear();
  });
  it('should return empty object if no token', () => {
    expect(getAuthHeaders()).toEqual({});
  });
  it('should return Authorization header if token in sessionStorage', () => {
    sessionStorage.setItem('access_token', 'abc');
    expect(getAuthHeaders()).toEqual({ Authorization: 'Bearer abc' });
  });
  it('should return Authorization header if token in localStorage', () => {
    localStorage.setItem('access_token', 'xyz');
    expect(getAuthHeaders()).toEqual({ Authorization: 'Bearer xyz' });
  });
});
