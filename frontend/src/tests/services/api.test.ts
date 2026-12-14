
import apiService from '../../services/api';

describe('apiService', () => {
  beforeEach(() => {
    global.fetch = jest.fn();
  });
  afterEach(() => {
    jest.resetAllMocks();
  });

  it('should login and return user data', async () => {
    (fetch as any).mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        accessToken: 'tok',
        userId: '1',
        name: 'Test',
        email: 't@t.com',
        role: 'EMPLOYEE',
        expiresIn: 1000,
      }),
      status: 200,
      headers: { get: () => 'application/json' },
    });
    const res = await apiService.login({ email: 't@t.com', password: 'pw' });
    expect(res).toHaveProperty('accessToken', 'tok');
    expect(res).toHaveProperty('userId', '1');
  });

  it('should register and return message', async () => {
    (fetch as any).mockResolvedValueOnce({
      ok: true,
      json: async () => ({ message: 'Registered' }),
      status: 200,
      headers: { get: () => 'application/json' },
    });
    const res = await apiService.register({ name: 'Test', email: 't@t.com', password: 'pw' });
    expect(res).toHaveProperty('message', 'Registered');
  });

  it('should get profile', async () => {
    (fetch as any).mockResolvedValueOnce({
      ok: true,
      json: async () => ({ id: '1', name: 'Test', email: 't@t.com', role: 'EMPLOYEE' }),
      status: 200,
      headers: { get: () => 'application/json' },
    });
    const res = await apiService.getProfile();
    expect(res).toHaveProperty('id', '1');
    expect(res).toHaveProperty('role', 'EMPLOYEE');
  });
});
