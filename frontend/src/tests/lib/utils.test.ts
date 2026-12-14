
import { cn, buildQueryParams, BuildQueryState } from '../../lib/utils';

describe('cn', () => {
  it('should merge class names and remove duplicates', () => {
    expect(cn('foo', 'bar', 'foo')).toContain('foo');
    expect(cn('foo', 'bar', 'foo')).toContain('bar');
  });
  it('should handle conditional classes', () => {
    expect(cn('foo', false && 'bar', undefined, null, 'baz')).toContain('foo');
    expect(cn('foo', false && 'bar', undefined, null, 'baz')).toContain('baz');
    expect(cn('foo', false && 'bar', undefined, null, 'baz')).not.toContain('bar');
  });
});

describe('buildQueryParams', () => {
  it('should build params with required fields', () => {
    const state: BuildQueryState = {
      page: 1,
      size: 10,
      sortPriority: [],
    };
    const params = buildQueryParams(state);
    expect(params.get('page')).toBe('1');
    expect(params.get('size')).toBe('10');
  });

  it('should add sortPriority entries', () => {
    const state: BuildQueryState = {
      page: 1,
      size: 10,
      sortPriority: [
        { key: 'amount', order: 'asc' },
        { key: 'status', order: 'desc' },
      ],
    };
    const params = buildQueryParams(state);
    const sortBy = params.getAll('sortBy');
    const sortOrder = params.getAll('sortOrder');
    expect(sortBy).toEqual(['amount', 'status']);
    expect(sortOrder).toEqual(['asc', 'desc']);
  });

  it('should add optional filters', () => {
    const state: BuildQueryState = {
      page: 2,
      size: 5,
      sortPriority: [],
      search: 'lunch',
      status: 'approved',
      expenseType: 'food',
      minAmount: '10',
      maxAmount: '100',
      startDate: '2024-01-01',
      endDate: '2024-01-31',
    };
    const params = buildQueryParams(state);
    expect(params.get('search')).toBe('lunch');
    expect(params.get('status')).toBe('approved');
    expect(params.get('expenseType')).toBe('food');
    expect(params.get('minAmount')).toBe('10');
    expect(params.get('maxAmount')).toBe('100');
    expect(params.get('startDate')).toBe('2024-01-01');
    expect(params.get('endDate')).toBe('2024-01-31');
  });
});
