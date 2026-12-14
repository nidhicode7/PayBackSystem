
import store from '../../store/index';

describe('store', () => {
  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
  });

  it('should be defined', () => {
    expect(store).toBeDefined();
  });

  it('should have auth and claims modules', () => {
    expect(store.state).toHaveProperty('auth');
    expect(store.state).toHaveProperty('claims');
  });

  it('should commit SET_AUTH and update state', () => {
    const user = { id: '1', name: 'Test', email: 't@t.com', role: 'EMPLOYEE' };
    store.commit('auth/SET_AUTH', { token: 'tok', user });
    expect(store.state.auth.token).toBe('tok');
    expect(store.state.auth.user).toEqual(user);
  });

  it('should commit CLEAR_AUTH and clear state', () => {
    store.commit('auth/CLEAR_AUTH');
    expect(store.state.auth.token).toBeNull();
    expect(store.state.auth.user).toBeNull();
  });

  it('should dispatch setSelectedRole and update state', async () => {
    await store.dispatch('auth/setSelectedRole', 'ADMIN');
    expect(store.state.auth.selectedRole).toBe('ADMIN');
  });
});
