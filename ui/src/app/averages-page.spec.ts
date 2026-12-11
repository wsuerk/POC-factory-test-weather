import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { App } from './app';

const UNREACHABLE = "The averages service can't be reached right now. Please try again in a few minutes.";

const ATTRIBUTION = { text: 'Weather data by Open-Meteo.com', url: 'https://open-meteo.com/', licence: 'CC BY 4.0' };

function imperialAnswer() {
  return {
    zip: '10001',
    units: 'imperial',
    days: 7,
    startDate: '2026-12-04',
    endDate: '2026-12-10',
    averages: {
      temperature: { value: 42.3, unit: '°F', days: 7, available: true },
      rainfall: { value: 0.1, unit: 'in', days: 7, available: true },
      wind: { value: 8.4, unit: 'mph', days: 7, available: true },
      humidity: { value: 71, unit: '%', days: 7, available: true },
    },
    missingData: [] as string[],
    attribution: { ...ATTRIBUTION },
  };
}

function metricAnswerWithGaps() {
  return {
    zip: '10001',
    units: 'metric',
    days: 7,
    startDate: '2026-12-03',
    endDate: '2026-12-09',
    averages: {
      temperature: { value: 5.7, unit: '°C', days: 6, available: true },
      rainfall: { value: 3.05, unit: 'mm', days: 6, available: true },
      wind: { value: 13.5, unit: 'km/h', days: 6, available: true },
      humidity: { value: null, unit: '%', days: 0, available: false },
    },
    missingData: [
      'Temperature readings are missing for 2026-12-05.',
      'No humidity readings are available for this period.',
    ],
    attribution: { ...ATTRIBUTION },
  };
}

const INVALID_ZIP_AND_DAYS = {
  error: 'invalid-input',
  message: "Some of the request's values are not valid.",
  fieldErrors: [
    { field: 'zip', message: 'Enter a known 5-digit US zip code.' },
    { field: 'days', message: 'Enter a whole number of days from 1 to 30.' },
  ],
};

const NO_DATA = { error: 'no-data', message: 'No weather data is available for this location.' };

const SOURCE_UNAVAILABLE = {
  error: 'source-unavailable',
  message: "Weather data can't be fetched right now. Please try again later.",
};

describe('averages page', () => {
  let fixture: ComponentFixture<App>;
  let http: HttpTestingController;

  async function createPage(): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(App);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  }

  function render(): void {
    fixture.detectChanges();
  }

  function root(): HTMLElement {
    return fixture.nativeElement as HTMLElement;
  }

  function el<T extends HTMLElement = HTMLElement>(testId: string): T | null {
    return root().querySelector<T>(`[data-testid="${testId}"]`);
  }

  function text(testId: string): string | undefined {
    return el(testId)?.textContent?.trim();
  }

  function input(testId: string): HTMLInputElement {
    const found = el<HTMLInputElement>(testId);
    if (!found) {
      throw new Error(`No element with data-testid="${testId}"`);
    }
    return found;
  }

  function type(testId: string, value: string): void {
    const field = input(testId);
    field.value = value;
    field.dispatchEvent(new Event('input', { bubbles: true }));
    render();
  }

  function chooseMetric(): void {
    input('units-metric').click();
    render();
  }

  function submit(): void {
    input('submit').click();
    render();
  }

  function pendingRequests(): TestRequest[] {
    return http.match((req) => req.url === '/averages');
  }

  function expectRequest(): TestRequest {
    return http.expectOne((req) => req.url === '/averages');
  }

  function answer(req: TestRequest, body: object, status = 200): void {
    if (status === 200) {
      req.flush(body);
    } else {
      req.flush(body, { status, statusText: 'Error' });
    }
    render();
  }

  function fill(zip: string, days: string): void {
    type('zip-input', zip);
    type('days-input', days);
  }

  function normalised(value: string | null | undefined): string {
    return (value ?? '').replace(/\s+/g, ' ').trim();
  }

  function labelsOf(field: HTMLInputElement): string[] {
    return Array.from(field.labels ?? []).map((label) => normalised(label.textContent));
  }

  function expectNoAverages(): void {
    expect(el('results')).toBeNull();
    for (const id of ['start-date', 'end-date', 'temperature', 'rainfall', 'wind', 'humidity', 'attribution']) {
      expect(el(id)).toBeNull();
    }
  }

  afterEach(() => {
    jest.useRealTimers();
  });

  describe('form', () => {
    beforeEach(createPage);

    it('shows labelled zip and days text fields', () => {
      const zip = input('zip-input');
      const days = input('days-input');
      expect(zip.tagName).toBe('INPUT');
      expect(zip.type).toBe('text');
      expect(labelsOf(zip)).toContain('Zip code');
      expect(days.tagName).toBe('INPUT');
      expect(days.type).toBe('text');
      expect(days.getAttribute('inputmode')).toBe('numeric');
      expect(labelsOf(days)).toContain('Days');
    });

    it('shows imperial and metric radios with imperial checked at first', () => {
      const imperial = input('units-imperial');
      const metric = input('units-metric');
      expect(imperial.type).toBe('radio');
      expect(imperial.name).toBe('units');
      expect(imperial.value).toBe('imperial');
      expect(imperial.checked).toBe(true);
      expect(labelsOf(imperial)).toContain('Imperial');
      expect(metric.type).toBe('radio');
      expect(metric.name).toBe('units');
      expect(metric.value).toBe('metric');
      expect(metric.checked).toBe(false);
      expect(labelsOf(metric)).toContain('Metric');
    });

    it('shows a Get averages submit button inside the form', () => {
      const button = input('submit');
      expect(button.tagName).toBe('BUTTON');
      expect(button.getAttribute('type')).toBe('submit');
      expect(button.textContent?.trim()).toBe('Get averages');
      expect(button.disabled).toBe(false);
      expect(button.closest('form')).not.toBeNull();
    });

    it('does no input checking of its own', () => {
      const form = input('submit').closest('form') as HTMLFormElement;
      expect(form.hasAttribute('novalidate')).toBe(true);
      for (const id of ['zip-input', 'days-input', 'units-imperial', 'units-metric']) {
        const field = input(id);
        for (const attr of ['required', 'min', 'max', 'pattern', 'maxlength']) {
          expect(field.hasAttribute(attr)).toBe(false);
        }
      }
    });

    it('shows no waiting note, results or errors before the first submit', () => {
      expect(input('zip-input').value).toBe('');
      expect(input('days-input').value).toBe('');
      expect(input('submit').disabled).toBe(false);
      for (const id of ['fetching', 'results', 'page-error', 'zip-error', 'days-error', 'units-error']) {
        expect(el(id)).toBeNull();
      }
    });
  });

  describe('request', () => {
    beforeEach(createPage);

    afterEach(() => {
      http.verify();
    });

    it('sends one GET /averages with the zip, days and imperial units by default', () => {
      fill('10001', '7');
      submit();

      const req = expectRequest();
      expect(req.request.method).toBe('GET');
      expect(req.request.url).toBe('/averages');
      expect(req.request.params.get('zip')).toBe('10001');
      expect(req.request.params.get('days')).toBe('7');
      expect(req.request.params.get('units')).toBe('imperial');
      expect(req.request.params.keys().sort()).toEqual(['days', 'units', 'zip']);
      req.flush(imperialAnswer());
    });

    it('sends metric units once Metric is chosen', () => {
      fill('10001', '7');
      chooseMetric();
      submit();

      const req = expectRequest();
      expect(req.request.params.get('units')).toBe('metric');
      req.flush(metricAnswerWithGaps());
    });

    it('sends an invalid zip and out-of-range days exactly as typed', () => {
      fill('1234X', '45');
      submit();

      const req = expectRequest();
      expect(req.request.params.get('zip')).toBe('1234X');
      expect(req.request.params.get('days')).toBe('45');
      expect(req.request.urlWithParams).toContain('zip=1234X');
      expect(req.request.urlWithParams).toContain('days=45');
      req.flush(INVALID_ZIP_AND_DAYS, { status: 400, statusText: 'Bad Request' });
    });

    it('sends values without trimming or converting them', () => {
      fill(' 10001 ', '07.5');
      submit();

      const req = expectRequest();
      expect(req.request.params.get('zip')).toBe(' 10001 ');
      expect(req.request.params.get('days')).toBe('07.5');
      req.flush(imperialAnswer());
    });

    it('sends empty fields to the API rather than stopping the submit', () => {
      submit();

      const req = expectRequest();
      expect(req.request.params.get('zip')).toBe('');
      expect(req.request.params.get('days')).toBe('');
      expect(req.request.params.get('units')).toBe('imperial');
      req.flush(INVALID_ZIP_AND_DAYS, { status: 400, statusText: 'Bad Request' });
    });
  });

  describe('results', () => {
    beforeEach(createPage);

    afterEach(() => {
      http.verify();
    });

    it('shows the period dates and imperial averages for a valid zip and 7 days', () => {
      fill('10001', '7');
      submit();
      const req = expectRequest();
      expect(req.request.params.get('units')).toBe('imperial');
      answer(req, imperialAnswer());

      expect(el('results')).not.toBeNull();
      expect(text('start-date')).toBe('2026-12-04');
      expect(text('end-date')).toBe('2026-12-10');
      expect(text('temperature')).toBe('42.3 °F');
      expect(text('rainfall')).toBe('0.10 in');
      expect(text('wind')).toBe('8.4 mph');
      expect(text('humidity')).toBe('71.0 %');
    });

    it('places the dates, averages and credit inside the results block', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), imperialAnswer());

      const results = el('results') as HTMLElement;
      for (const id of ['start-date', 'end-date', 'temperature', 'rainfall', 'wind', 'humidity', 'attribution']) {
        expect(results.querySelector(`[data-testid="${id}"]`)).not.toBeNull();
      }
    });

    it('labels each average with its measurement name', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), imperialAnswer());

      const resultsText = normalised(el('results')?.textContent);
      for (const name of ['Temperature', 'Rainfall', 'Wind', 'Humidity']) {
        expect(resultsText).toContain(name);
      }
      for (const id of ['temperature', 'rainfall', 'wind', 'humidity']) {
        expect(text(id)).not.toMatch(/Temperature|Rainfall|Wind|Humidity/);
      }
    });

    it('shows the Open-Meteo CC BY 4.0 credit exactly as the API gives it', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), imperialAnswer());

      const attribution = el('attribution') as HTMLElement;
      expect(attribution).not.toBeNull();
      expect(normalised(attribution.textContent)).toBe('Weather data by Open-Meteo.com CC BY 4.0');
      const link = attribution.querySelector('a') as HTMLAnchorElement;
      expect(link).not.toBeNull();
      expect(link.getAttribute('href')).toBe('https://open-meteo.com/');
      expect(normalised(link.textContent)).toBe('Weather data by Open-Meteo.com');
    });

    it('takes the credit text, link and licence from the response', () => {
      fill('10001', '7');
      submit();
      const body = imperialAnswer();
      body.attribution = { text: 'Data from Example Weather', url: 'https://weather.example/terms', licence: 'CC BY-SA 2.0' };
      answer(expectRequest(), body);

      const attribution = el('attribution') as HTMLElement;
      expect(normalised(attribution.textContent)).toBe('Data from Example Weather CC BY-SA 2.0');
      const link = attribution.querySelector('a') as HTMLAnchorElement;
      expect(link.getAttribute('href')).toBe('https://weather.example/terms');
      expect(normalised(link.textContent)).toBe('Data from Example Weather');
    });

    it('shows whole numbers with fixed decimals', () => {
      fill('10001', '7');
      submit();
      const body = imperialAnswer();
      body.averages.temperature.value = 70;
      body.averages.rainfall.value = 2;
      body.averages.wind.value = 0;
      body.averages.humidity.value = 100;
      answer(expectRequest(), body);

      expect(text('temperature')).toBe('70.0 °F');
      expect(text('rainfall')).toBe('2.00 in');
      expect(text('wind')).toBe('0.0 mph');
      expect(text('humidity')).toBe('100.0 %');
    });

    it('rounds values to one decimal, or two for rainfall', () => {
      fill('10001', '7');
      submit();
      const body = imperialAnswer();
      body.averages.temperature.value = 42.34;
      body.averages.rainfall.value = 0.126;
      body.averages.wind.value = 8.36;
      body.averages.humidity.value = 71.04;
      answer(expectRequest(), body);

      expect(text('temperature')).toBe('42.3 °F');
      expect(text('rainfall')).toBe('0.13 in');
      expect(text('wind')).toBe('8.4 mph');
      expect(text('humidity')).toBe('71.0 %');
    });

    it('shows metric averages with °C, mm and km/h and the credit', () => {
      fill('10001', '7');
      chooseMetric();
      submit();
      const req = expectRequest();
      expect(req.request.params.get('units')).toBe('metric');
      answer(req, metricAnswerWithGaps());

      expect(text('start-date')).toBe('2026-12-03');
      expect(text('end-date')).toBe('2026-12-09');
      expect(text('temperature')).toBe('5.7 °C');
      expect(text('rainfall')).toBe('3.05 mm');
      expect(text('wind')).toBe('13.5 km/h');
      expect(normalised(el('attribution')?.textContent)).toBe('Weather data by Open-Meteo.com CC BY 4.0');
      expect(el('attribution')?.querySelector('a')?.getAttribute('href')).toBe('https://open-meteo.com/');
    });

    it('shows an unavailable measurement as Unavailable instead of a number', () => {
      fill('10001', '7');
      chooseMetric();
      submit();
      answer(expectRequest(), metricAnswerWithGaps());

      expect(text('humidity')).toBe('Unavailable');
    });

    it('shows Unavailable whatever value comes with an unavailable measurement', () => {
      fill('10001', '7');
      submit();
      const body = imperialAnswer();
      body.averages.temperature = { value: 55.5, unit: '°F', days: 0, available: false };
      body.averages.rainfall = { value: 0, unit: 'in', days: 0, available: false };
      answer(expectRequest(), body);

      expect(text('temperature')).toBe('Unavailable');
      expect(text('rainfall')).toBe('Unavailable');
      expect(text('wind')).toBe('8.4 mph');
    });

    it('uses the units in the response rather than the chosen radio', () => {
      fill('10001', '7');
      submit();
      const req = expectRequest();
      expect(req.request.params.get('units')).toBe('imperial');
      const body = metricAnswerWithGaps();
      body.missingData = [];
      answer(req, body);

      expect(text('temperature')).toBe('5.7 °C');
      expect(text('rainfall')).toBe('3.05 mm');
      expect(text('wind')).toBe('13.5 km/h');
    });

    it('shows units exactly as the response names them', () => {
      fill('10001', '7');
      chooseMetric();
      submit();
      const body = imperialAnswer();
      body.averages.temperature.unit = 'K';
      body.averages.rainfall.unit = 'cm';
      body.averages.wind.unit = 'm/s';
      body.averages.humidity.unit = 'percent';
      answer(expectRequest(), body);

      expect(text('temperature')).toBe('42.3 K');
      expect(text('rainfall')).toBe('0.10 cm');
      expect(text('wind')).toBe('8.4 m/s');
      expect(text('humidity')).toBe('71.0 percent');
    });
  });

  describe('incomplete data', () => {
    beforeEach(createPage);

    afterEach(() => {
      http.verify();
    });

    it('lists each missing-data note inside the results, in order', () => {
      fill('10001', '7');
      chooseMetric();
      submit();
      answer(expectRequest(), metricAnswerWithGaps());

      const list = el('missing-data') as HTMLElement;
      expect(list).not.toBeNull();
      expect(el('results')?.contains(list)).toBe(true);
      const items = Array.from(list.querySelectorAll('li')).map((li) => li.textContent?.trim());
      expect(items).toEqual([
        'Temperature readings are missing for 2026-12-05.',
        'No humidity readings are available for this period.',
      ]);
    });

    it('shows no missing-data list when nothing is missing', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), imperialAnswer());

      expect(el('results')).not.toBeNull();
      expect(el('missing-data')).toBeNull();
    });
  });

  describe('errors', () => {
    beforeEach(createPage);

    afterEach(() => {
      http.verify();
    });

    it('shows each rejected field problem next to its field', () => {
      fill('1234X', '45');
      submit();
      answer(expectRequest(), INVALID_ZIP_AND_DAYS, 400);

      expect(text('zip-error')).toBe('Enter a known 5-digit US zip code.');
      expect(text('days-error')).toBe('Enter a whole number of days from 1 to 30.');
      expect(el('units-error')).toBeNull();
    });

    it('places each field error after its field', () => {
      fill('1234X', '45');
      submit();
      answer(expectRequest(), INVALID_ZIP_AND_DAYS, 400);

      const follows = (a: Element, b: Element) =>
        (a.compareDocumentPosition(b) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0;
      const zipError = el('zip-error') as HTMLElement;
      const daysError = el('days-error') as HTMLElement;
      expect(follows(input('zip-input'), zipError)).toBe(true);
      expect(follows(zipError, input('days-input'))).toBe(true);
      expect(follows(input('days-input'), daysError)).toBe(true);
      expect(follows(daysError, input('units-imperial'))).toBe(true);
    });

    it('shows a units problem next to the units radios', () => {
      fill('10001', '7');
      submit();
      answer(
        expectRequest(),
        {
          error: 'invalid-input',
          message: "Some of the request's values are not valid.",
          fieldErrors: [{ field: 'units', message: 'Choose imperial or metric units.' }],
        },
        400,
      );

      expect(text('units-error')).toBe('Choose imperial or metric units.');
      expect(
        (input('units-metric').compareDocumentPosition(el('units-error') as HTMLElement) &
          Node.DOCUMENT_POSITION_FOLLOWING) !==
          0,
      ).toBe(true);
      expect(el('zip-error')).toBeNull();
      expect(el('days-error')).toBeNull();
    });

    it('shows no averages and no page error when the input is rejected', () => {
      fill('1234X', '45');
      submit();
      answer(expectRequest(), INVALID_ZIP_AND_DAYS, 400);

      expectNoAverages();
      expect(el('page-error')).toBeNull();
    });

    it('says no weather data is available and shows no averages', () => {
      fill('99999', '7');
      submit();
      answer(expectRequest(), NO_DATA, 404);

      expect(text('page-error')).toBe('No weather data is available for this location.');
      expectNoAverages();
    });

    it("says weather data can't be fetched right now and shows no averages", () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), SOURCE_UNAVAILABLE, 503);

      expect(text('page-error')).toBe("Weather data can't be fetched right now. Please try again later.");
      expectNoAverages();
    });

    it('shows the API message for no data rather than a fixed text', () => {
      fill('99999', '7');
      submit();
      answer(expectRequest(), { error: 'no-data', message: 'Nothing recorded near this place.' }, 404);

      expect(text('page-error')).toBe('Nothing recorded near this place.');
    });

    it('shows the API message for a service outage rather than a fixed text', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), { error: 'source-unavailable', message: 'Upstream is having a moment.' }, 503);

      expect(text('page-error')).toBe('Upstream is having a moment.');
    });

    it('shows the unreachable message after a network error', () => {
      fill('10001', '7');
      submit();
      expectRequest().error(new ProgressEvent('error'), { status: 0, statusText: 'Unknown Error' });
      render();

      expect(text('page-error')).toBe(UNREACHABLE);
      expectNoAverages();
    });

    it('shows the unreachable message for an unexpected server error', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), { error: 'boom', message: 'Internal failure.' }, 500);

      expect(text('page-error')).toBe(UNREACHABLE);
      expectNoAverages();
    });

    it('shows the unreachable message for an unexpected error body', () => {
      fill('10001', '7');
      submit();
      const req = expectRequest();
      req.flush('Not Found', { status: 404, statusText: 'Not Found' });
      render();

      expect(text('page-error')).toBe(UNREACHABLE);
      expectNoAverages();
    });
  });

  describe('time limit', () => {
    beforeEach(async () => {
      jest.useFakeTimers();
      await createPage();
    });

    it('shows the unreachable message when no answer arrives within 20 seconds', () => {
      fill('10001', '7');
      submit();
      const req = expectRequest();

      jest.advanceTimersByTime(19_000);
      render();
      expect(el('page-error')).toBeNull();
      expect(text('fetching')).toBe('Fetching averages…');

      jest.advanceTimersByTime(1_500);
      render();
      expect(req.cancelled).toBe(true);
      expect(text('page-error')).toBe(UNREACHABLE);
      expectNoAverages();
      expect(el('fetching')).toBeNull();
      expect(input('submit').disabled).toBe(false);
    });
  });

  describe('waiting', () => {
    beforeEach(createPage);

    afterEach(() => {
      http.verify();
    });

    it('shows the fetching note and disables submit while waiting', () => {
      fill('10001', '7');
      submit();
      const req = expectRequest();

      expect(text('fetching')).toBe('Fetching averages…');
      expect(input('submit').disabled).toBe(true);

      answer(req, imperialAnswer());
      expect(el('fetching')).toBeNull();
      expect(input('submit').disabled).toBe(false);
    });

    it('removes the fetching note and enables submit after a failure', () => {
      fill('10001', '7');
      submit();
      const req = expectRequest();
      expect(input('submit').disabled).toBe(true);

      answer(req, SOURCE_UNAVAILABLE, 503);
      expect(el('fetching')).toBeNull();
      expect(input('submit').disabled).toBe(false);
    });

    it('sends no second request when the form is submitted while one is pending', () => {
      fill('10001', '7');
      submit();
      const form = input('submit').closest('form') as HTMLFormElement;
      form.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
      render();
      input('submit').click();
      render();

      const requests = pendingRequests();
      expect(requests.length).toBe(1);
      answer(requests[0], imperialAnswer());
    });

    it('clears earlier results as soon as a new request starts', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), metricAnswerWithGaps());
      expect(el('results')).not.toBeNull();

      submit();
      const req = expectRequest();
      expect(el('results')).toBeNull();
      expect(el('missing-data')).toBeNull();
      expect(text('fetching')).toBe('Fetching averages…');

      answer(req, imperialAnswer());
      expect(text('temperature')).toBe('42.3 °F');
    });

    it('clears an earlier page error as soon as a new request starts', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), NO_DATA, 404);
      expect(el('page-error')).not.toBeNull();

      submit();
      const req = expectRequest();
      expect(el('page-error')).toBeNull();

      answer(req, imperialAnswer());
      expect(el('page-error')).toBeNull();
      expect(el('results')).not.toBeNull();
    });

    it('clears earlier field errors as soon as a new request starts', () => {
      fill('1234X', '45');
      submit();
      answer(expectRequest(), INVALID_ZIP_AND_DAYS, 400);
      expect(el('zip-error')).not.toBeNull();

      type('zip-input', '10001');
      type('days-input', '7');
      submit();
      const req = expectRequest();
      expect(el('zip-error')).toBeNull();
      expect(el('days-error')).toBeNull();

      answer(req, imperialAnswer());
      expect(el('zip-error')).toBeNull();
      expect(el('results')).not.toBeNull();
    });

    it('replaces earlier results with a later error', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), imperialAnswer());

      submit();
      answer(expectRequest(), SOURCE_UNAVAILABLE, 503);
      expect(el('results')).toBeNull();
      expect(text('page-error')).toBe("Weather data can't be fetched right now. Please try again later.");
    });
  });

  describe('fields keep their values', () => {
    beforeEach(createPage);

    afterEach(() => {
      http.verify();
    });

    function expectFieldsKept(zip: string, days: string): void {
      expect(input('zip-input').value).toBe(zip);
      expect(input('days-input').value).toBe(days);
      expect(input('units-metric').checked).toBe(true);
      expect(input('units-imperial').checked).toBe(false);
    }

    it('after a successful answer', () => {
      fill('10001', '7');
      chooseMetric();
      submit();
      answer(expectRequest(), metricAnswerWithGaps());
      expectFieldsKept('10001', '7');
    });

    it('after a rejected answer', () => {
      fill('1234X', '45');
      chooseMetric();
      submit();
      answer(expectRequest(), INVALID_ZIP_AND_DAYS, 400);
      expectFieldsKept('1234X', '45');
    });

    it('after a no-data answer', () => {
      fill('99999', '3');
      chooseMetric();
      submit();
      answer(expectRequest(), NO_DATA, 404);
      expectFieldsKept('99999', '3');
    });

    it('after a service-down answer', () => {
      fill('10001', '30');
      chooseMetric();
      submit();
      answer(expectRequest(), SOURCE_UNAVAILABLE, 503);
      expectFieldsKept('10001', '30');
    });

    it('after the service cannot be reached', () => {
      fill('10001', '1');
      chooseMetric();
      submit();
      expectRequest().error(new ProgressEvent('error'), { status: 0, statusText: 'Unknown Error' });
      render();
      expectFieldsKept('10001', '1');
    });

    it('keeps imperial checked after a successful imperial answer', () => {
      fill('10001', '7');
      submit();
      answer(expectRequest(), imperialAnswer());
      expect(input('zip-input').value).toBe('10001');
      expect(input('days-input').value).toBe('7');
      expect(input('units-imperial').checked).toBe(true);
    });
  });
});
