import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Greeting } from './greeting.model';
import { GreetingService } from './greeting.service';

describe('GreetingService', () => {
  let service: GreetingService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(GreetingService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('gets the greeting for a name from the API', () => {
    let received: Greeting | undefined;
    service.greet('Ada').subscribe((greeting) => (received = greeting));

    const request = http.expectOne((req) => req.url === '/greeting');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('name')).toBe('Ada');
    request.flush({ message: 'Hello, Ada!' });

    expect(received).toEqual({ message: 'Hello, Ada!' });
  });
});
