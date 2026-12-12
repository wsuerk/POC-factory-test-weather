import { expect, Page, Request, Route, test } from '@playwright/test';

// Scenario tests for the weather averages page. The Averages API is mocked with page.route, so nothing here touches
// the network. Every test also checks the request the page sent: path /averages and the fields exactly as entered.

const AVERAGES_ROUTE = '**/averages?**';
const UNREACHABLE =
  "The averages service can't be reached right now. Please try again in a few minutes.";
const CREDIT = {
  text: 'Weather data by Open-Meteo.com, licensed under CC BY 4.0.',
  url: 'https://open-meteo.com/',
};

interface Entries {
  zip: string;
  days: string;
  units: 'Imperial' | 'Metric';
}

function zipField(page: Page) {
  return page.getByLabel('Zip code', { exact: true });
}

function daysField(page: Page) {
  return page.getByLabel('Days', { exact: true });
}

function unitsRadio(page: Page, units: Entries['units']) {
  return page.getByRole('radio', { name: units, exact: true });
}

function submitButton(page: Page) {
  return page.getByRole('button', { name: 'Get averages' });
}

async function enter(page: Page, entries: Entries): Promise<void> {
  await zipField(page).fill(entries.zip);
  await daysField(page).fill(entries.days);
  await unitsRadio(page, entries.units).check();
}

async function expectEntriesKept(page: Page, entries: Entries): Promise<void> {
  await expect(zipField(page)).toHaveValue(entries.zip);
  await expect(daysField(page)).toHaveValue(entries.days);
  await expect(unitsRadio(page, entries.units)).toBeChecked();
  const other = entries.units === 'Imperial' ? 'Metric' : 'Imperial';
  await expect(unitsRadio(page, other)).not.toBeChecked();
}

function expectRequest(
  request: Request | undefined,
  expected: { zip: string; days: string; units: string },
): void {
  expect(request, 'the page should have called the averages API').toBeDefined();
  const url = new URL(request!.url());
  expect(request!.method()).toBe('GET');
  expect(url.pathname).toBe('/averages');
  expect(url.searchParams.get('zip')).toBe(expected.zip);
  expect(url.searchParams.get('days')).toBe(expected.days);
  expect(url.searchParams.get('units')).toBe(expected.units);
}

/** Answers every averages request with the given status and JSON body, and remembers the last request. */
async function answerAverages(
  page: Page,
  status: number,
  body: unknown,
): Promise<() => Request | undefined> {
  let last: Request | undefined;
  await page.route(AVERAGES_ROUTE, (route) => {
    last = route.request();
    return route.fulfill({
      status,
      contentType: status === 200 ? 'application/json' : 'application/problem+json',
      body: JSON.stringify(body),
    });
  });
  return () => last;
}

/** Holds every averages request open, never answering, and hands back the held routes. */
async function holdAverages(page: Page): Promise<Route[]> {
  const held: Route[] = [];
  await page.route(AVERAGES_ROUTE, (route) => {
    held.push(route);
  });
  return held;
}

test.describe('averages page', () => {
  test('shows imperial averages with dates, rounded values, units and the credit', async ({
    page,
  }) => {
    const lastRequest = await answerAverages(page, 200, {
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
      attribution: CREDIT,
    });
    const entries: Entries = { zip: '98101', days: '7', units: 'Imperial' };

    await page.goto('/');
    await expect(unitsRadio(page, 'Imperial')).toBeChecked();
    await zipField(page).fill(entries.zip);
    await daysField(page).fill(entries.days);
    await submitButton(page).click();

    const results = page.getByTestId('results');
    await expect(results).toBeVisible();
    expectRequest(lastRequest(), { zip: '98101', days: '7', units: 'imperial' });

    await expect(results.getByTestId('period-start')).toHaveText('2026-12-05');
    await expect(results.getByTestId('period-end')).toHaveText('2026-12-11');

    await expect(results.locator('[data-testid^="average-"]')).toHaveCount(4);
    const rowIds = await results
      .locator('[data-testid^="average-"]')
      .evaluateAll((rows) => rows.map((row) => row.getAttribute('data-testid')));
    expect(rowIds).toEqual([
      'average-temperature',
      'average-rainfall',
      'average-wind',
      'average-humidity',
    ]);

    await expect(results.getByTestId('average-temperature')).toContainText('Temperature');
    await expect(results.getByTestId('average-rainfall')).toContainText('Rainfall');
    await expect(results.getByTestId('average-wind')).toContainText('Wind');
    await expect(results.getByTestId('average-humidity')).toContainText('Humidity');

    await expect(results.getByTestId('temperature-value')).toHaveText('48.0 °F');
    await expect(results.getByTestId('rainfall-value')).toHaveText('0.10 in');
    await expect(results.getByTestId('wind-value')).toHaveText('7.7 mph');
    await expect(results.getByTestId('humidity-value')).toHaveText('64.9 %');

    await expect(results.getByTestId('attribution')).toHaveText(CREDIT.text);
    await expect(results.getByRole('link', { name: CREDIT.text })).toHaveAttribute(
      'href',
      CREDIT.url,
    );

    await expect(page.getByTestId('missing-data')).toHaveCount(0);
    await expect(page.getByTestId('form-error')).toBeHidden();
    await expectEntriesKept(page, entries);
  });

  test('shows metric averages with the missing-data message and an unavailable measurement', async ({
    page,
  }) => {
    const missingData = 'Rainfall is missing for 2026-12-07 and 2026-12-08.';
    const lastRequest = await answerAverages(page, 200, {
      startDate: '2026-11-12',
      endDate: '2026-12-11',
      days: 30,
      units: 'metric',
      averages: {
        temperature: { value: -3.4412, unit: '°C', days: 30, available: true },
        rainfall: { value: null, unit: 'mm', days: 0, available: false },
        wind: { value: 12, unit: 'km/h', days: 28, available: true },
        humidity: { value: 81.24, unit: '%', days: 30, available: true },
      },
      missingData,
      attribution: CREDIT,
    });
    const entries: Entries = { zip: '55401', days: '30', units: 'Metric' };

    await page.goto('/');
    await enter(page, entries);
    await submitButton(page).click();

    const results = page.getByTestId('results');
    await expect(results).toBeVisible();
    expectRequest(lastRequest(), { zip: '55401', days: '30', units: 'metric' });

    await expect(results.getByTestId('period-start')).toHaveText('2026-11-12');
    await expect(results.getByTestId('period-end')).toHaveText('2026-12-11');

    await expect(results.getByTestId('temperature-value')).toHaveText('-3.4 °C');
    await expect(results.getByTestId('wind-value')).toHaveText('12.0 km/h');
    await expect(results.getByTestId('humidity-value')).toHaveText('81.2 %');

    await expect(results.getByTestId('missing-data')).toHaveText(missingData);

    await expect(results.getByTestId('average-rainfall')).toContainText('Rainfall');
    await expect(results.getByTestId('rainfall-value')).toHaveText('Not available');
    await expect(results.getByTestId('average-rainfall')).not.toContainText('mm');

    await expect(results.getByTestId('attribution')).toHaveText(CREDIT.text);
    await expect(results.getByRole('link', { name: CREDIT.text })).toHaveAttribute(
      'href',
      CREDIT.url,
    );

    await expectEntriesKept(page, entries);
  });

  test('shows the rejected zip and days messages next to their fields with no averages', async ({
    page,
  }) => {
    const zipMessage = '00000 is not a known US zip code.';
    const daysMessage = 'Days must be a whole number from 1 to 30.';
    const lastRequest = await answerAverages(page, 400, {
      type: 'about:blank',
      title: 'Invalid input',
      status: 400,
      detail: 'One or more fields are invalid.',
      errors: { zip: zipMessage, days: daysMessage },
    });
    const entries: Entries = { zip: '00000', days: '45', units: 'Imperial' };

    await page.goto('/');
    await enter(page, entries);
    await submitButton(page).click();

    await expect(page.getByTestId('zip-error')).toHaveText(zipMessage);
    await expect(page.getByTestId('days-error')).toHaveText(daysMessage);
    expectRequest(lastRequest(), { zip: '00000', days: '45', units: 'imperial' });

    await expect(page.getByTestId('results')).toBeHidden();
    await expectEntriesKept(page, entries);
  });

  test('shows the no-data message for a location without weather data and no averages', async ({
    page,
  }) => {
    const detail = 'No weather data is available for this location.';
    const lastRequest = await answerAverages(page, 404, {
      type: 'about:blank',
      title: 'No weather data',
      status: 404,
      detail,
    });
    const entries: Entries = { zip: '99950', days: '10', units: 'Metric' };

    await page.goto('/');
    await enter(page, entries);
    await submitButton(page).click();

    await expect(page.getByTestId('form-error')).toHaveText(detail);
    expectRequest(lastRequest(), { zip: '99950', days: '10', units: 'metric' });

    await expect(page.getByTestId('results')).toBeHidden();
    await expectEntriesKept(page, entries);
  });

  test('shows the waiting state, then the unreachable message when the request fails', async ({
    page,
  }) => {
    const held = await holdAverages(page);
    const entries: Entries = { zip: '02134', days: '14', units: 'Imperial' };

    await page.goto('/');
    await enter(page, entries);
    await submitButton(page).click();

    await expect(page.getByTestId('fetching')).toHaveText('Fetching averages…');
    await expect(submitButton(page)).toBeDisabled();
    await expect.poll(() => held.length).toBe(1);
    expectRequest(held[0].request(), { zip: '02134', days: '14', units: 'imperial' });

    await held[0].abort();

    await expect(page.getByTestId('form-error')).toHaveText(UNREACHABLE);
    await expect(page.getByTestId('fetching')).toBeHidden();
    await expect(page.getByTestId('results')).toBeHidden();
    await expect(submitButton(page)).toBeEnabled();
    await expectEntriesKept(page, entries);
  });

  test('shows the unreachable message when the service gives no answer within 20 seconds', async ({
    page,
  }) => {
    await page.clock.install();
    const held = await holdAverages(page);
    const entries: Entries = { zip: '60601', days: '3', units: 'Metric' };

    await page.goto('/');
    await enter(page, entries);
    await submitButton(page).click();

    await expect(page.getByTestId('fetching')).toHaveText('Fetching averages…');
    await expect(submitButton(page)).toBeDisabled();
    await expect.poll(() => held.length).toBe(1);
    expectRequest(held[0].request(), { zip: '60601', days: '3', units: 'metric' });

    await page.clock.runFor(21_000);

    await expect(page.getByTestId('form-error')).toHaveText(UNREACHABLE);
    await expect(page.getByTestId('fetching')).toBeHidden();
    await expect(page.getByTestId('results')).toBeHidden();
    await expect(submitButton(page)).toBeEnabled();
    await expectEntriesKept(page, entries);
  });
});
