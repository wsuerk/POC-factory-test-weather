import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting, TestRequest } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

const ATTRIBUTION = 'Weather data by Open-Meteo.com, licensed under CC BY 4.0 (https://open-meteo.com/).';

const ZIP_PROBLEM = 'Zip code is invalid: it must be a five-digit US zip code.';
const DAYS_PROBLEM = 'Days is required and must be a whole number from 1 to 30.';
const UNITS_PROBLEM = "Units must be 'imperial' or 'metric'.";

const CANT_FETCH = "Weather data can't be fetched right now. Please try again later.";
const NO_DATA = 'No weather data was found for this location.';

interface Average {
  value: number | null;
  unit: string;
}

function okBody(overrides: {
  units?: string;
  temperature?: Average;
  rainfall?: Average;
  wind?: Average;
  humidity?: Average;
  messages?: string[];
} = {}) {
  return {
    zipCode: '10001',
    units: overrides.units ?? 'imperial',
    startDate: '2026-11-27',
    endDate: '2026-12-03',
    averages: {
      temperature: overrides.temperature ?? { value: 46.6, unit: '°F' },
      rainfall: overrides.rainfall ?? { value: 0.1, unit: 'in' },
      wind: overrides.wind ?? { value: 9.2, unit: 'mph' },
      humidity: overrides.humidity ?? { value: 67.1, unit: '%' },
    },
    messages: overrides.messages ?? [],
    attribution: ATTRIBUTION,
  };
}

describe('Weather averages page', () => {
  let fixture: ComponentFixture<App>;
  let httpMock: HttpTestingController;

  function root(): HTMLElement {
    return fixture.nativeElement as HTMLElement;
  }

  function byTestId<T extends HTMLElement = HTMLElement>(id: string): T | null {
    return root().querySelector<T>(`[data-testid="${id}"]`);
  }

  function text(id: string): string {
    const el = byTestId(id);
    expect(el, `expected [data-testid="${id}"] to be present`).not.toBeNull();
    return (el!.textContent ?? '').replace(/\s+/g, ' ').trim();
  }

  async function render(): Promise<void> {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  async function type(id: string, value: string): Promise<void> {
    const input = byTestId<HTMLInputElement>(id);
    expect(input, `expected [data-testid="${id}"] to be present`).not.toBeNull();
    input!.value = value;
    input!.dispatchEvent(new Event('input', { bubbles: true }));
    input!.dispatchEvent(new Event('change', { bubbles: true }));
    await render();
  }

  async function chooseMetric(): Promise<void> {
    const radio = byTestId<HTMLInputElement>('units-metric');
    expect(radio).not.toBeNull();
    radio!.click();
    await render();
  }

  async function submit(): Promise<void> {
    const button = byTestId<HTMLButtonElement>('submit');
    expect(button).not.toBeNull();
    button!.click();
    await render();
  }

  function onlyRequest(): TestRequest {
    const requests = httpMock.match(() => true);
    expect(requests.length).toBe(1);
    const req = requests[0];
    expect(req.request.method).toBe('GET');
    expect(req.request.url).toBe('/averages');
    return req;
  }

  async function submitWith(zip: string, days: string): Promise<TestRequest> {
    await type('zip-input', zip);
    await type('days-input', days);
    await submit();
    return onlyRequest();
  }

  async function answerOk(req: TestRequest, body: object): Promise<void> {
    req.flush(body);
    await render();
  }

  async function answerError(req: TestRequest, status: number, statusText: string, body: object): Promise<void> {
    req.flush(body, { status, statusText });
    await render();
  }

  function expectNoFieldErrors(): void {
    expect(byTestId('zip-error')).toBeNull();
    expect(byTestId('days-error')).toBeNull();
    expect(byTestId('units-error')).toBeNull();
    expect(byTestId('form-error')).toBeNull();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(App);
    await render();
  });

  afterEach(() => {
    httpMock.verify();
  });

  // ---------------------------------------------------------------- SC0014

  it('SC0014 shows the dates, the four labelled averages and the credit for 10001 and 7 days', async () => {
    expect(byTestId<HTMLInputElement>('units-imperial')?.checked).toBe(true);

    const req = await submitWith('10001', '7');
    expect(req.request.params.get('zip')).toBe('10001');
    expect(req.request.params.get('days')).toBe('7');
    expect(req.request.params.get('units')).toBe('imperial');

    await answerOk(req, okBody());

    const results = byTestId('results');
    expect(results).not.toBeNull();
    expect(text('start-date')).toBe('2026-11-27');
    expect(text('end-date')).toBe('2026-12-03');
    expect(results!.querySelector('[data-testid="start-date"]')).not.toBeNull();
    expect(results!.querySelector('[data-testid="end-date"]')).not.toBeNull();

    expect(text('average-temperature')).toBe('46.6 °F');
    expect(text('average-rainfall')).toBe('0.1 in');
    expect(text('average-wind')).toBe('9.2 mph');
    expect(text('average-humidity')).toBe('67.1 %');
    for (const id of ['average-temperature', 'average-rainfall', 'average-wind', 'average-humidity', 'attribution']) {
      expect(results!.querySelector(`[data-testid="${id}"]`), `${id} inside results`).not.toBeNull();
    }

    expect(text('attribution')).toBe(ATTRIBUTION);

    expect(byTestId('messages')).toBeNull();
    expect(byTestId('page-message')).toBeNull();
    expectNoFieldErrors();
  });

  it('SC0014 labels the dates and the averages visibly', async () => {
    const req = await submitWith('10001', '7');
    await answerOk(req, okBody());

    const resultsText = text('results');
    for (const label of ['From', 'To', 'Temperature', 'Rainfall', 'Wind', 'Humidity']) {
      expect(resultsText).toContain(label);
    }
  });

  it('SC0014 shows the page heading, the labelled form and Imperial selected before any submit', async () => {
    expect(root().querySelector('h1')?.textContent?.trim()).toBe('Weather averages');

    const labels = Array.from(root().querySelectorAll('label')).map((l) => (l.textContent ?? '').trim());
    expect(labels.some((l) => l.includes('Zip code'))).toBe(true);
    expect(labels.some((l) => l.includes('Days back'))).toBe(true);
    expect(labels.some((l) => l.includes('Imperial'))).toBe(true);
    expect(labels.some((l) => l.includes('Metric'))).toBe(true);
    expect(root().textContent).toContain('Units');

    expect(byTestId<HTMLInputElement>('units-imperial')?.checked).toBe(true);
    expect(byTestId<HTMLInputElement>('units-metric')?.checked).toBe(false);
    expect(byTestId<HTMLInputElement>('units-imperial')?.type).toBe('radio');
    expect(byTestId<HTMLInputElement>('units-metric')?.type).toBe('radio');
    expect(text('submit')).toBe('Get averages');
    expect(byTestId('submit')?.closest('form')).not.toBeNull();
  });

  it('SC0014 (metric) sends units=metric and shows the unit labels from the response', async () => {
    await chooseMetric();
    const req = await submitWith('10001', '7');
    expect(req.request.params.get('units')).toBe('metric');

    await answerOk(
      req,
      okBody({
        units: 'metric',
        temperature: { value: 8.1, unit: '°C' },
        rainfall: { value: 2.5, unit: 'mm' },
        wind: { value: 14.8, unit: 'km/h' },
        humidity: { value: 67.1, unit: '%' },
      }),
    );

    expect(text('average-temperature')).toBe('8.1 °C');
    expect(text('average-rainfall')).toBe('2.5 mm');
    expect(text('average-wind')).toBe('14.8 km/h');
    expect(text('average-humidity')).toBe('67.1 %');
  });

  it('SC0014 (labels from response) shows the unit the API returns even when it differs from the chosen units', async () => {
    const req = await submitWith('10001', '7');
    expect(req.request.params.get('units')).toBe('imperial');
    await answerOk(
      req,
      okBody({
        temperature: { value: 3, unit: '°C' },
        rainfall: { value: 4, unit: 'mm' },
        wind: { value: 5, unit: 'km/h' },
      }),
    );

    expect(text('average-temperature')).toBe('3 °C');
    expect(text('average-rainfall')).toBe('4 mm');
    expect(text('average-wind')).toBe('5 km/h');
  });

  it('SC0014 (before submit) sends no request and shows no results', async () => {
    await type('zip-input', '10001');
    await type('days-input', '7');

    httpMock.expectNone(() => true);
    expect(byTestId('results')).toBeNull();
    expect(byTestId('page-message')).toBeNull();
    expectNoFieldErrors();
  });

  it('SC0014 (form submit) a submit event on the form sends exactly one request', async () => {
    await type('zip-input', '10001');
    await type('days-input', '7');
    const form = byTestId('submit')!.closest('form')!;
    form.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
    await render();

    const req = onlyRequest();
    expect(req.request.params.get('zip')).toBe('10001');
    expect(req.request.params.get('days')).toBe('7');
    req.flush(okBody());
    await render();
  });

  it('SC0014 (form kept) keeps the typed zip, days and chosen units after the answer', async () => {
    await chooseMetric();
    const req = await submitWith('10001', '7');
    await answerOk(req, okBody({ units: 'metric' }));

    expect(byTestId<HTMLInputElement>('zip-input')?.value).toBe('10001');
    expect(byTestId<HTMLInputElement>('days-input')?.value).toBe('7');
    expect(byTestId<HTMLInputElement>('units-metric')?.checked).toBe(true);
  });

  // ---------------------------------------------------------------- SC0015

  it('SC0015 shows humidity as Unavailable and the missing-readings message beside the results', async () => {
    const req = await submitWith('10001', '7');
    await answerOk(
      req,
      okBody({
        humidity: { value: null, unit: '%' },
        messages: ['No humidity readings were found for the period.'],
      }),
    );

    expect(text('average-temperature')).toBe('46.6 °F');
    expect(text('average-rainfall')).toBe('0.1 in');
    expect(text('average-wind')).toBe('9.2 mph');

    const humidity = text('average-humidity');
    expect(humidity).toBe('Unavailable');
    expect(humidity).not.toMatch(/\d/);

    const results = byTestId('results')!;
    const items = Array.from(results.querySelectorAll('[data-testid="messages"] li')).map((li) =>
      (li.textContent ?? '').trim(),
    );
    expect(items).toEqual(['No humidity readings were found for the period.']);

    expect(text('attribution')).toBe(ATTRIBUTION);
    expect(byTestId('page-message')).toBeNull();
  });

  it('SC0015 (two messages) shows both messages in the order given', async () => {
    const req = await submitWith('10001', '7');
    await answerOk(
      req,
      okBody({ messages: ['No readings for 2026-11-29.', 'Humidity is missing for 2026-11-30.'] }),
    );

    const items = Array.from(byTestId('results')!.querySelectorAll('[data-testid="messages"] li')).map((li) =>
      (li.textContent ?? '').trim(),
    );
    expect(items).toEqual(['No readings for 2026-11-29.', 'Humidity is missing for 2026-11-30.']);
  });

  it('SC0015 (other nulls) shows any null average as Unavailable, never as 0', async () => {
    const req = await submitWith('10001', '7');
    await answerOk(
      req,
      okBody({
        temperature: { value: null, unit: '°F' },
        rainfall: { value: 0, unit: 'in' },
        wind: { value: null, unit: 'mph' },
        humidity: { value: null, unit: '%' },
        messages: ['No readings for the period.'],
      }),
    );

    expect(text('average-temperature')).toBe('Unavailable');
    expect(text('average-rainfall')).toBe('0 in');
    expect(text('average-wind')).toBe('Unavailable');
    expect(text('average-humidity')).toBe('Unavailable');
  });

  // ---------------------------------------------------------------- SC0016

  it('SC0016 sends ABCDE to the API and shows the zip problem next to the zip field with no averages', async () => {
    const req = await submitWith('ABCDE', '7');
    expect(req.request.params.get('zip')).toBe('ABCDE');
    expect(req.request.params.get('days')).toBe('7');
    expect(req.request.params.get('units')).toBe('imperial');

    await answerError(req, 400, 'Bad Request', { message: 'Invalid request.', problems: [ZIP_PROBLEM] });

    expect(text('zip-error')).toBe(ZIP_PROBLEM);
    expect(byTestId('days-error')).toBeNull();
    expect(byTestId('units-error')).toBeNull();
    expect(byTestId('form-error')).toBeNull();
    expect(byTestId('results')).toBeNull();
    expect(byTestId('page-message')).toBeNull();
  });

  it('SC0016 (empty zip) sends zip as the empty string and shows the same zip problem', async () => {
    await type('days-input', '7');
    await submit();
    const req = onlyRequest();
    expect(req.request.params.get('zip')).toBe('');
    expect(req.request.params.has('zip')).toBe(true);

    await answerError(req, 400, 'Bad Request', { message: 'Invalid request.', problems: [ZIP_PROBLEM] });

    expect(text('zip-error')).toBe(ZIP_PROBLEM);
    expect(byTestId('results')).toBeNull();
  });

  it('SC0016 (as typed) sends zip and days untrimmed and unconverted', async () => {
    const req = await submitWith(' 1000 ', '07');
    expect(req.request.params.get('zip')).toBe(' 1000 ');
    expect(req.request.params.get('days')).toBe('07');
    await answerError(req, 400, 'Bad Request', { message: 'Invalid request.', problems: [ZIP_PROBLEM] });
  });

  it('SC0016 (no page checks) has no input constraints and never disables submit', async () => {
    for (const id of ['zip-input', 'days-input']) {
      const input = byTestId<HTMLInputElement>(id)!;
      for (const attr of ['required', 'min', 'max', 'minlength', 'maxlength', 'pattern']) {
        expect(input.hasAttribute(attr), `${id} has ${attr}`).toBe(false);
      }
    }
    expect(byTestId<HTMLInputElement>('days-input')?.type).toBe('text');
    expect(byTestId<HTMLButtonElement>('submit')?.disabled).toBe(false);

    await type('zip-input', 'ABCDE');
    await type('days-input', 'abc');
    expect(byTestId<HTMLButtonElement>('submit')?.disabled).toBe(false);
  });

  it('SC0016 (keeps input) keeps the rejected zip in the form after the 400', async () => {
    const req = await submitWith('ABCDE', '7');
    await answerError(req, 400, 'Bad Request', { message: 'Invalid request.', problems: [ZIP_PROBLEM] });

    expect(byTestId<HTMLInputElement>('zip-input')?.value).toBe('ABCDE');
    expect(byTestId<HTMLInputElement>('days-input')?.value).toBe('7');
  });

  // ---------------------------------------------------------------- SC0017

  it('SC0017 sends 1234 and 45 and shows the zip and days problems next to their fields with no averages', async () => {
    const req = await submitWith('1234', '45');
    expect(req.request.params.get('zip')).toBe('1234');
    expect(req.request.params.get('days')).toBe('45');

    await answerError(req, 400, 'Bad Request', {
      message: 'Invalid request.',
      problems: [ZIP_PROBLEM, DAYS_PROBLEM],
    });

    expect(text('zip-error')).toBe(ZIP_PROBLEM);
    expect(text('days-error')).toBe(DAYS_PROBLEM);
    expect(byTestId('units-error')).toBeNull();
    expect(byTestId('form-error')).toBeNull();
    expect(byTestId('results')).toBeNull();
    expect(byTestId('page-message')).toBeNull();
  });

  it('SC0017 (days only) puts a lone days problem next to the days field', async () => {
    const req = await submitWith('10001', '0');
    expect(req.request.params.get('days')).toBe('0');
    await answerError(req, 400, 'Bad Request', { message: 'Invalid request.', problems: [DAYS_PROBLEM] });

    expect(text('days-error')).toBe(DAYS_PROBLEM);
    expect(byTestId('zip-error')).toBeNull();
    expect(byTestId('units-error')).toBeNull();
    expect(byTestId('results')).toBeNull();
  });

  it('SC0017 (units problem) fills units-error when the 400 holds the units problem too', async () => {
    const req = await submitWith('1234', 'abc');
    expect(req.request.params.get('days')).toBe('abc');
    await answerError(req, 400, 'Bad Request', {
      message: 'Invalid request.',
      problems: [ZIP_PROBLEM, DAYS_PROBLEM, UNITS_PROBLEM],
    });

    expect(text('zip-error')).toBe(ZIP_PROBLEM);
    expect(text('days-error')).toBe(DAYS_PROBLEM);
    expect(text('units-error')).toBe(UNITS_PROBLEM);
    expect(byTestId('form-error')).toBeNull();
    expect(byTestId('results')).toBeNull();
  });

  it('SC0017 (unknown problem) puts an unmatched problem text in form-error', async () => {
    const req = await submitWith('10001', '7');
    await answerError(req, 400, 'Bad Request', {
      message: 'Invalid request.',
      problems: ['Something else went wrong.'],
    });

    expect(text('form-error')).toBe('Something else went wrong.');
    expect(byTestId('zip-error')).toBeNull();
    expect(byTestId('days-error')).toBeNull();
    expect(byTestId('units-error')).toBeNull();
    expect(byTestId('results')).toBeNull();
    expect(byTestId('page-message')).toBeNull();
  });

  it('SC0017 (several unknown problems) joins unmatched problems with a space in form-error', async () => {
    const req = await submitWith('1234', '7');
    await answerError(req, 400, 'Bad Request', {
      message: 'Invalid request.',
      problems: [ZIP_PROBLEM, 'First odd problem.', 'Second odd problem.'],
    });

    expect(text('zip-error')).toBe(ZIP_PROBLEM);
    expect(text('form-error')).toBe('First odd problem. Second odd problem.');
  });

  it('SC0017 (no problems array) shows the 400 message in form-error', async () => {
    const req = await submitWith('10001', '7');
    await answerError(req, 400, 'Bad Request', { message: 'The request could not be read.' });

    expect(text('form-error')).toBe('The request could not be read.');
    expect(byTestId('zip-error')).toBeNull();
    expect(byTestId('days-error')).toBeNull();
    expect(byTestId('units-error')).toBeNull();
    expect(byTestId('results')).toBeNull();
    expect(byTestId('page-message')).toBeNull();
  });

  it('SC0017 (400 after 200) removes the earlier results', async () => {
    const first = await submitWith('10001', '7');
    await answerOk(first, okBody());
    expect(byTestId('results')).not.toBeNull();

    const second = await submitWith('1234', '45');
    await answerError(second, 400, 'Bad Request', {
      message: 'Invalid request.',
      problems: [ZIP_PROBLEM, DAYS_PROBLEM],
    });

    expect(byTestId('results')).toBeNull();
    expect(text('zip-error')).toBe(ZIP_PROBLEM);
    expect(text('days-error')).toBe(DAYS_PROBLEM);
  });

  it('SC0017 (200 after 400) removes the field errors', async () => {
    const first = await submitWith('1234', '45');
    await answerError(first, 400, 'Bad Request', {
      message: 'Invalid request.',
      problems: [ZIP_PROBLEM, DAYS_PROBLEM, UNITS_PROBLEM, 'Odd problem.'],
    });
    expect(byTestId('zip-error')).not.toBeNull();
    expect(byTestId('form-error')).not.toBeNull();

    const second = await submitWith('10001', '7');
    await answerOk(second, okBody());

    expectNoFieldErrors();
    expect(byTestId('results')).not.toBeNull();
    expect(text('average-temperature')).toBe('46.6 °F');
  });

  it('SC0017 (new submit clears) clears the old field errors as soon as the user submits again', async () => {
    const first = await submitWith('1234', '45');
    await answerError(first, 400, 'Bad Request', {
      message: 'Invalid request.',
      problems: [ZIP_PROBLEM, DAYS_PROBLEM],
    });

    const second = await submitWith('10001', '7');
    expectNoFieldErrors();
    await answerOk(second, okBody());
  });

  // ---------------------------------------------------------------- SC0018

  it("SC0018 shows the can't-fetch message and no averages when the API answers 503", async () => {
    const req = await submitWith('10001', '7');
    await answerError(req, 503, 'Service Unavailable', { message: 'Service unavailable.' });

    expect(text('page-message')).toBe(CANT_FETCH);
    expect(byTestId('results')).toBeNull();
    expectNoFieldErrors();
  });

  it("SC0018 (network error) shows the can't-fetch message when there is no answer", async () => {
    const req = await submitWith('10001', '7');
    req.error(new ProgressEvent('error'));
    await render();

    expect(text('page-message')).toBe(CANT_FETCH);
    expect(byTestId('results')).toBeNull();
    expectNoFieldErrors();
  });

  it("SC0018 (500) shows the can't-fetch message for a 500", async () => {
    const req = await submitWith('10001', '7');
    await answerError(req, 500, 'Internal Server Error', { message: 'Internal error.' });

    expect(text('page-message')).toBe(CANT_FETCH);
    expect(byTestId('results')).toBeNull();
    expectNoFieldErrors();
  });

  it('SC0018 (503 after 200) removes the earlier results', async () => {
    const first = await submitWith('10001', '7');
    await answerOk(first, okBody());
    expect(byTestId('results')).not.toBeNull();

    const second = await submitWith('10001', '7');
    await answerError(second, 503, 'Service Unavailable', { message: 'Service unavailable.' });

    expect(byTestId('results')).toBeNull();
    expect(text('page-message')).toBe(CANT_FETCH);
  });

  it('SC0018 (200 after 503) removes the page message', async () => {
    const first = await submitWith('10001', '7');
    await answerError(first, 503, 'Service Unavailable', { message: 'Service unavailable.' });
    expect(byTestId('page-message')).not.toBeNull();

    const second = await submitWith('10001', '7');
    await answerOk(second, okBody());

    expect(byTestId('page-message')).toBeNull();
    expect(byTestId('results')).not.toBeNull();
  });

  it('SC0018 (400 after 503) removes the page message and shows the field error', async () => {
    const first = await submitWith('10001', '7');
    await answerError(first, 503, 'Service Unavailable', { message: 'Service unavailable.' });

    const second = await submitWith('ABCDE', '7');
    await answerError(second, 400, 'Bad Request', { message: 'Invalid request.', problems: [ZIP_PROBLEM] });

    expect(byTestId('page-message')).toBeNull();
    expect(text('zip-error')).toBe(ZIP_PROBLEM);
  });

  // ------------------------------------------------- 404 (item, no scenario)

  it('No data (404, no scenario) says no weather data was found and shows no averages', async () => {
    const req = await submitWith('99950', '7');
    await answerError(req, 404, 'Not Found', { message: 'No data found for this location.' });

    expect(text('page-message')).toBe(NO_DATA);
    expect(byTestId('results')).toBeNull();
    expectNoFieldErrors();
  });
});
