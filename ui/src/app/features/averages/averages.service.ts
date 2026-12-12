import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, timeout } from 'rxjs';
import { AveragesQuery, AveragesResult } from './averages.model';

/** How long the page waits for the averages before it gives up. */
export const AVERAGES_TIMEOUT_MS = 20_000;

/** Data access for the averages feature: the feature's only HTTP call. */
@Injectable({ providedIn: 'root' })
export class AveragesService {
  private readonly http = inject(HttpClient);

  get(query: AveragesQuery): Observable<AveragesResult> {
    const params = new HttpParams({ fromObject: { ...query } });
    return this.http.get<AveragesResult>('/averages', { params }).pipe(timeout(AVERAGES_TIMEOUT_MS));
  }
}
