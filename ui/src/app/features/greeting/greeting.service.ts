import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Greeting } from './greeting.model';

/** Data access for the greeting feature: the feature's only HTTP calls. */
@Injectable({ providedIn: 'root' })
export class GreetingService {
  private readonly http = inject(HttpClient);

  greet(name: string): Observable<Greeting> {
    return this.http.get<Greeting>('/greeting', { params: { name } });
  }
}
