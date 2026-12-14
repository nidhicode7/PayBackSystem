
import { formatDate, formatDateTime, formatMoney } from '../../lib/formatters';

describe('formatters', () => {
  it('should format date correctly', () => {
    expect(formatDate('2024-01-15')).toMatch(/Jan/);
    expect(formatDate(new Date('2024-01-15'))).toMatch(/Jan/);
  });

  it('should format date and time correctly', () => {
    expect(formatDateTime('2024-01-15T13:45:00')).toMatch(/Jan/);
    expect(formatDateTime(new Date('2024-01-15T13:45:00'))).toMatch(/Jan/);
    expect(formatDateTime('2024-01-15T13:45:00')).toMatch(/1:45/);
  });

  it('should format money as INR', () => {
    expect(formatMoney(123456)).toContain('₹');
    expect(formatMoney(123456)).toMatch(/1,23,456/);
    expect(formatMoney(0)).toBe('₹0.00');
  });
});
