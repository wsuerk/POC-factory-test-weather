import { AverageValuePipe } from './average-value.pipe';

describe('AverageValuePipe', () => {
  const pipe = new AverageValuePipe();

  it.each([
    [48.02857142857143, '°F', 1, '48.0 °F'],
    [0.099, 'in', 2, '0.10 in'],
    [7.7, 'mph', 1, '7.7 mph'],
    [64.85714285714286, '%', 1, '64.9 %'],
    [-3.4412, '°C', 1, '-3.4 °C'],
    [2.349, 'mm', 2, '2.35 mm'],
    [12, 'km/h', 1, '12.0 km/h'],
  ])('shows %d with %s to %i decimals as %s', (value, unit, decimals, expected) => {
    expect(pipe.transform({ value, unit, days: 7, available: true }, decimals)).toBe(expected);
  });

  it('shows Not available, with no unit, for an unavailable average', () => {
    expect(pipe.transform({ value: null, unit: 'mm', days: 0, available: false }, 2)).toBe('Not available');
  });

  it('shows Not available when the API marks a value unavailable', () => {
    expect(pipe.transform({ value: 3, unit: 'mm', days: 0, available: false }, 2)).toBe('Not available');
  });

  it('shows Not available when an available average has no value', () => {
    expect(pipe.transform({ value: null, unit: 'mm', days: 1, available: true }, 2)).toBe('Not available');
  });
});
