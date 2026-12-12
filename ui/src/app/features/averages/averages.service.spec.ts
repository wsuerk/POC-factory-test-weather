import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TimeoutError } from 'rxjs';
import { AveragesResult } from './averages.model';
import { AVERAGES_TIMEOUT_MS, AveragesService } from './averages.service';

describe('AveragesService', () => {
  let service: AveragesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AveragesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    jest.useRealTimers();
  });

  it('gets the averages from the relative path with the fields as entered', () => {
    let received: AveragesResult | undefined;
    service.get({ zip: ' 98101', days: '45 ', units: 'metric' }).subscribe((result) => (received = result));

    const request = http.expectOne((req) => req.url === '/averages');
    expect(request.request.method).toBe('GET');
    expect(request.request.urlWithParams).toBe('/averages?zip=%2098101&days=45%20&units=metric');
    const body = { startDate: '2026-12-05' } as AveragesResult;
    request.flush(body);

    expect(received).toEqual(body);
  });

  it('sends empty fields as empty values', () => {
    service.get({ zip: '', days: '', units: 'imperial' }).subscribe();

    const request = http.expectOne((req) => req.url === '/averages');
    expect(request.request.params.get('zip')).toBe('');
    expect(request.request.params.get('days')).toBe('');
    expect(request.request.params.get('units')).toBe('imperial');
    request.flush({});
  });

  it('gives up after 20 seconds without an answer', () => {
    jest.useFakeTimers();
    let failure: unknown;
    service.get({ zip: '98101', days: '7', units: 'imperial' }).subscribe({ error: (error) => (failure = error) });
    const request = http.expectOne((req) => req.url === '/averages');

    jest.advanceTimersByTime(AVERAGES_TIMEOUT_MS - 1);
    expect(failure).toBeUndefined();
    jest.advanceTimersByTime(1);

    expect(failure).toBeInstanceOf(TimeoutError);
    expect(request.cancelled).toBe(true);
  });

  it('waits 20 seconds', () => {
    expect(AVERAGES_TIMEOUT_MS).toBe(20_000);
  });
});
