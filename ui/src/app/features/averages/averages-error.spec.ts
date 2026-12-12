import { HttpErrorResponse } from '@angular/common/http';
import { TimeoutError } from 'rxjs';
import { toAveragesError, UNREACHABLE_MESSAGE } from './averages-error';

function problem(status: number, body: unknown): HttpErrorResponse {
  return new HttpErrorResponse({ status, error: body });
}

describe('toAveragesError', () => {
  it('puts each rejected field message next to its field', () => {
    const error = toAveragesError(
      problem(400, {
        detail: 'One or more fields are invalid.',
        errors: { zip: 'Bad zip.', days: 'Bad days.', units: 'Bad units.' },
      }),
    );

    expect(error).toEqual({ fields: { zip: 'Bad zip.', days: 'Bad days.', units: 'Bad units.' }, form: null });
  });

  it('shows only the fields the API rejected', () => {
    const error = toAveragesError(problem(400, { detail: 'Invalid.', errors: { units: 'Bad units.' } }));

    expect(error).toEqual({ fields: { units: 'Bad units.' }, form: null });
  });

  it('shows a problem not tied to a field above the form', () => {
    const error = toAveragesError(
      problem(400, { detail: 'Invalid.', errors: { zip: 'Bad zip.', region: 'Only US places.' } }),
    );

    expect(error).toEqual({ fields: { zip: 'Bad zip.' }, form: 'Only US places.' });
  });

  it('joins several problems not tied to a field', () => {
    const error = toAveragesError(problem(400, { detail: 'Invalid.', errors: { a: 'First.', b: 'Second.' } }));

    expect(error).toEqual({ fields: {}, form: 'First. Second.' });
  });

  it('shows the detail above the form for a 400 with no field errors', () => {
    expect(toAveragesError(problem(400, { detail: 'Invalid.', errors: {} }))).toEqual({
      fields: {},
      form: 'Invalid.',
    });
    expect(toAveragesError(problem(400, { detail: 'Invalid.' }))).toEqual({ fields: {}, form: 'Invalid.' });
  });

  it('ignores error entries that are not messages', () => {
    const error = toAveragesError(problem(400, { detail: 'Invalid.', errors: { zip: 42, days: null } }));

    expect(error).toEqual({ fields: {}, form: 'Invalid.' });
  });

  it('ignores errors that are not an object', () => {
    expect(toAveragesError(problem(400, { detail: 'Invalid.', errors: 'zip' }))).toEqual({
      fields: {},
      form: 'Invalid.',
    });
    expect(toAveragesError(problem(400, { detail: 'Invalid.', errors: null }))).toEqual({
      fields: {},
      form: 'Invalid.',
    });
  });

  it.each([
    [404, 'No weather data is available for this location.'],
    [503, "Weather data can't be fetched right now. Please try again later."],
    [500, 'Something broke.'],
  ])('shows the detail of a %i above the form', (status, detail) => {
    expect(toAveragesError(problem(status, { title: 'Problem', detail }))).toEqual({ fields: {}, form: detail });
  });

  it.each([
    ['a network failure', new HttpErrorResponse({ status: 0, error: new ProgressEvent('error') })],
    ['an HTML error page', problem(502, '<html>Bad gateway</html>')],
    ['an error with no body', problem(500, null)],
    ['a problem with no detail', problem(500, { title: 'Problem' })],
    ['a detail that is not text', problem(500, { detail: 7 })],
    ['a timeout', new TimeoutError()],
    ['any other failure', new Error('boom')],
  ])('says the service cannot be reached for %s', (_, error) => {
    expect(toAveragesError(error)).toEqual({ fields: {}, form: UNREACHABLE_MESSAGE });
  });

  it('uses the exact unreachable message', () => {
    expect(UNREACHABLE_MESSAGE).toBe(
      "The averages service can't be reached right now. Please try again in a few minutes.",
    );
  });
});
