import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, of, Subject, throwError } from 'rxjs';
import { AveragesPage } from './averages-page';
import { UNREACHABLE_MESSAGE } from './averages-error';
import { AveragesQuery, AveragesResult } from './averages.model';
import { AveragesService } from './averages.service';

const RESULT: AveragesResult = {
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
};

function problem(status: number, body: unknown): Observable<never> {
  return throwError(() => new HttpErrorResponse({ status, error: body }));
}

describe('AveragesPage', () => {
  const get = jest.fn<Observable<AveragesResult>, [AveragesQuery]>();
  let fixture: ComponentFixture<AveragesPage>;
  let page: HTMLElement;

  beforeEach(async () => {
    get.mockReset();
    await TestBed.configureTestingModule({
      imports: [AveragesPage],
      providers: [{ provide: AveragesService, useValue: { get } }],
    }).compileComponents();
    fixture = TestBed.createComponent(AveragesPage);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  function input(id: string): HTMLInputElement {
    return page.querySelector<HTMLInputElement>(`#${id}`)!;
  }

  function radio(value: string): HTMLInputElement {
    return page.querySelector<HTMLInputElement>(`input[type="radio"][value="${value}"]`)!;
  }

  function button(): HTMLButtonElement {
    return page.querySelector('button')!;
  }

  function byTestId(testId: string): HTMLElement | null {
    return page.querySelector(`[data-testid="${testId}"]`);
  }

  function type(id: string, value: string): void {
    const field = input(id);
    field.value = value;
    field.dispatchEvent(new Event('input'));
  }

  async function enterAndSubmit(zip: string, days: string, units?: 'imperial' | 'metric'): Promise<void> {
    type('zip', zip);
    type('days', days);
    if (units) {
      radio(units).click();
    }
    button().click();
    await fixture.whenStable();
  }

  it('starts with empty fields, imperial chosen and nothing shown', () => {
    expect(input('zip').value).toBe('');
    expect(input('days').value).toBe('');
    expect(radio('imperial').checked).toBe(true);
    expect(radio('metric').checked).toBe(false);
    expect(button().disabled).toBe(false);
    expect(button().textContent?.trim()).toBe('Get averages');
    expect(byTestId('results')).toBeNull();
    expect(byTestId('fetching')).toBeNull();
    expect(byTestId('form-error')).toBeNull();
  });

  it('does no input checking of its own', () => {
    expect(page.querySelector('form')?.hasAttribute('novalidate')).toBe(true);
    expect(input('days').type).toBe('text');
    for (const attribute of ['required', 'min', 'max', 'pattern', 'maxlength']) {
      expect(page.querySelector(`[${attribute}]`)).toBeNull();
    }
  });

  it('sends the fields exactly as entered and shows the results, keeping the fields', async () => {
    get.mockReturnValue(of(RESULT));

    await enterAndSubmit(' 98101 ', 'abc', 'metric');

    expect(get).toHaveBeenCalledWith({ zip: ' 98101 ', days: 'abc', units: 'metric' });
    expect(byTestId('results')).not.toBeNull();
    expect(byTestId('temperature-value')?.textContent?.trim()).toBe('48.0 °F');
    expect(byTestId('form-error')).toBeNull();
    expect(input('zip').value).toBe(' 98101 ');
    expect(input('days').value).toBe('abc');
    expect(radio('metric').checked).toBe(true);
  });

  it('shows the waiting note and disables the button until the answer arrives', async () => {
    const answer = new Subject<AveragesResult>();
    get.mockReturnValue(answer);

    await enterAndSubmit('98101', '7');

    expect(byTestId('fetching')?.textContent?.trim()).toBe('Fetching averages…');
    expect(byTestId('fetching')?.getAttribute('role')).toBe('status');
    expect(button().disabled).toBe(true);

    answer.next(RESULT);
    await fixture.whenStable();

    expect(byTestId('fetching')).toBeNull();
    expect(button().disabled).toBe(false);
    expect(byTestId('results')).not.toBeNull();
  });

  it('shows each rejected field next to its field and no results', async () => {
    get.mockReturnValue(
      problem(400, { detail: 'Invalid.', errors: { zip: 'Bad zip.', days: 'Bad days.', units: 'Bad units.' } }),
    );

    await enterAndSubmit('00000', '45');

    expect(byTestId('zip-error')?.textContent?.trim()).toBe('Bad zip.');
    expect(byTestId('days-error')?.textContent?.trim()).toBe('Bad days.');
    expect(byTestId('units-error')?.textContent?.trim()).toBe('Bad units.');
    expect(byTestId('form-error')).toBeNull();
    expect(byTestId('results')).toBeNull();
    expect(input('zip').value).toBe('00000');
    expect(input('days').value).toBe('45');
    expect(radio('imperial').checked).toBe(true);
  });

  it('shows only the field errors the API reports', async () => {
    get.mockReturnValue(problem(400, { detail: 'Invalid.', errors: { units: 'Bad units.' } }));

    await enterAndSubmit('98101', '7');

    expect(byTestId('units-error')?.textContent?.trim()).toBe('Bad units.');
    expect(byTestId('zip-error')).toBeNull();
    expect(byTestId('days-error')).toBeNull();
  });

  it('shows a problem not tied to a field just above the form', async () => {
    get.mockReturnValue(problem(503, { detail: "Weather data can't be fetched right now. Please try again later." }));

    await enterAndSubmit('98101', '7');

    const message = byTestId('form-error');
    expect(message?.textContent?.trim()).toBe("Weather data can't be fetched right now. Please try again later.");
    expect(message?.nextElementSibling?.tagName).toBe('FORM');
    expect(byTestId('results')).toBeNull();
    expect(byTestId('fetching')).toBeNull();
    expect(button().disabled).toBe(false);
  });

  it('shows the unreachable message when the request fails without a problem', async () => {
    get.mockReturnValue(problem(0, null));

    await enterAndSubmit('98101', '7');

    expect(byTestId('form-error')?.textContent?.trim()).toBe(UNREACHABLE_MESSAGE);
    expect(byTestId('results')).toBeNull();
    expect(button().disabled).toBe(false);
  });

  it('clears earlier results and messages at once when submitted again', async () => {
    get.mockReturnValue(problem(404, { detail: 'No weather data.' }));
    await enterAndSubmit('98101', '7');
    expect(byTestId('form-error')).not.toBeNull();

    get.mockReturnValue(of(RESULT));
    await enterAndSubmit('98101', '7');
    expect(byTestId('results')).not.toBeNull();

    get.mockReturnValue(new Subject<AveragesResult>());
    await enterAndSubmit('98101', '7');

    expect(byTestId('results')).toBeNull();
    expect(byTestId('form-error')).toBeNull();
    expect(byTestId('fetching')).not.toBeNull();
  });

  it('clears earlier field errors at once when submitted again', async () => {
    get.mockReturnValue(problem(400, { errors: { zip: 'Bad zip.' } }));
    await enterAndSubmit('00000', '7');
    expect(byTestId('zip-error')).not.toBeNull();

    get.mockReturnValue(new Subject<AveragesResult>());
    await enterAndSubmit('98101', '7');

    expect(byTestId('zip-error')).toBeNull();
  });

  it('shows only the latest request answer', async () => {
    const first = new Subject<AveragesResult>();
    const second = new Subject<AveragesResult>();
    get.mockReturnValueOnce(first).mockReturnValueOnce(second);

    await enterAndSubmit('11111', '7');
    type('zip', '22222');
    // The button is disabled while waiting, so submit the form itself.
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    expect(get).toHaveBeenLastCalledWith({ zip: '22222', days: '7', units: 'imperial' });
    first.next({ ...RESULT, startDate: 'first' });
    await fixture.whenStable();

    expect(byTestId('results')).toBeNull();
    expect(first.observed).toBe(false);

    second.next({ ...RESULT, startDate: 'second' });
    await fixture.whenStable();

    expect(byTestId('period-start')?.textContent?.trim()).toBe('second');
  });

  it('stops listening for answers when the page is destroyed', async () => {
    const answer = new Subject<AveragesResult>();
    get.mockReturnValue(answer);
    await enterAndSubmit('98101', '7');

    fixture.destroy();

    expect(answer.observed).toBe(false);
  });
});
