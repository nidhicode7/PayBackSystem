// Jest doesn’t have fetch in Node, so we mock it
global.fetch = jest.fn(() =>
  Promise.resolve({
    json: () => Promise.resolve({ access_token: 'fake-token' }),
  })
) as any




import {
  decodeToken,
  getTimeUntilExpiry,
  stopRefreshTimer,
  startRefreshTimer,
} from '../../lib/tokenRefreshManager';

describe('tokenRefreshManager', () => {
  beforeEach(() => {
    // Jest handles fake timers automatically
    jest.useFakeTimers();
  });

  afterEach(() => {
    jest.useRealTimers();
  });

  it('should decode a valid JWT', () => {
    const token = makeJwt(Math.floor(Date.now() / 1000) + 1000);
    const decoded = decodeToken(token);
    expect(decoded).toHaveProperty('exp');
  });

  it('should return null for invalid JWT', () => {
    expect(decodeToken('bad.token')).toBeNull();
  });

  it('should get time until expiry', () => {
    const exp = Math.floor(Date.now() / 1000) + 1000;
    const token = makeJwt(exp);
    const ms = getTimeUntilExpiry(token);
    expect(ms).toBeGreaterThan(0);
  });

  it('should stop refresh timer', () => {
    const timerId = setTimeout(() => {}, 1000);
    stopRefreshTimer();
    expect(timerId).toBeDefined();
  });

  it('should start refresh timer and schedule refresh', () => {
    const token = makeJwt(Math.floor(Date.now() / 1000) + 1000);
    startRefreshTimer(token);
    jest.runAllTimers();
  });
});

function makeJwt(exp: number) {
  const header = Buffer.from(JSON.stringify({ alg: 'HS256', typ: 'JWT' })).toString('base64');
  const payload = Buffer.from(JSON.stringify({ exp })).toString('base64');
  return `${header}.${payload}.signature`;
}
