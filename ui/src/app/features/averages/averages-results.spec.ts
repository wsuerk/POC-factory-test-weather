import { TestBed } from '@angular/core/testing';
import { AveragesResults } from './averages-results';
import { AveragesResult } from './averages.model';

function averagesResult(overrides: Partial<AveragesResult> = {}): AveragesResult {
  return {
    startDate: '2026-12-05',
    endDate: '2026-12-11',
    days: 7,
    units: 'imperial',
    averages: {
      temperature: { value: 48.02857142857143, unit: '°F', days: 7, available: true },
      rainfall: { value: 0.099, unit: 'in', days: 7, available: true },
      wind: { value: 7.7, unit: 'mph', days: 7, available: true },
      humidity: { value: 64.85714285714286, unit: '%', days: 7, available: true },
    },
    missingData: null,
    attribution: { text: 'Weather data by Open-Meteo.com, licensed under CC BY 4.0.', url: 'https://open-meteo.com/' },
    ...overrides,
  };
}

async function render(result: AveragesResult): Promise<HTMLElement> {
  const fixture = TestBed.createComponent(AveragesResults);
  fixture.componentRef.setInput('result', result);
  await fixture.whenStable();
  return fixture.nativeElement as HTMLElement;
}

function text(root: HTMLElement, testId: string): string | undefined {
  return root.querySelector(`[data-testid="${testId}"]`)?.textContent?.trim();
}

describe('AveragesResults', () => {
  it('shows the period dates as the API returns them', async () => {
    const root = await render(averagesResult());

    expect(text(root, 'period-start')).toBe('2026-12-05');
    expect(text(root, 'period-end')).toBe('2026-12-11');
  });

  it('shows one labelled row per measurement in order, rounded and with the API units', async () => {
    const root = await render(averagesResult());

    const rows = Array.from(root.querySelectorAll('[data-testid^="average-"]'));
    expect(rows.map((row) => row.getAttribute('data-testid'))).toEqual([
      'average-temperature',
      'average-rainfall',
      'average-wind',
      'average-humidity',
    ]);
    expect(rows.map((row) => row.querySelector('dt')?.textContent?.trim())).toEqual([
      'Temperature',
      'Rainfall',
      'Wind',
      'Humidity',
    ]);
    expect(text(root, 'temperature-value')).toBe('48.0 °F');
    expect(text(root, 'rainfall-value')).toBe('0.10 in');
    expect(text(root, 'wind-value')).toBe('7.7 mph');
    expect(text(root, 'humidity-value')).toBe('64.9 %');
  });

  it('shows Not available for an unavailable measurement and keeps its label', async () => {
    const result = averagesResult();
    result.averages.rainfall = { value: null, unit: 'mm', days: 0, available: false };
    const root = await render(result);

    expect(text(root, 'average-rainfall')).toContain('Rainfall');
    expect(text(root, 'rainfall-value')).toBe('Not available');
  });

  it('shows the credit exactly, linked to its URL', async () => {
    const root = await render(averagesResult());

    const credit = root.querySelector<HTMLAnchorElement>('a[data-testid="attribution"]');
    expect(credit?.textContent?.trim()).toBe('Weather data by Open-Meteo.com, licensed under CC BY 4.0.');
    expect(credit?.getAttribute('href')).toBe('https://open-meteo.com/');
  });

  it('shows no missing-data note when nothing is missing', async () => {
    const root = await render(averagesResult());

    expect(root.querySelector('[data-testid="missing-data"]')).toBeNull();
  });

  it('shows the missing-data note when the API reports one', async () => {
    const root = await render(averagesResult({ missingData: 'Rainfall is missing for 2026-12-07.' }));

    expect(text(root, 'missing-data')).toBe('Rainfall is missing for 2026-12-07.');
  });
});
