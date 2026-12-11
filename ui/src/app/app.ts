import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { Subscription, timeout } from 'rxjs';

type Units = 'imperial' | 'metric';
type Field = 'zip' | 'days' | 'units';

interface Average {
  value: number | null;
  unit: string;
  days: number;
  available: boolean;
}

interface AveragesResponse {
  zip: string;
  units: string;
  days: number;
  startDate: string;
  endDate: string;
  averages: { temperature: Average; rainfall: Average; wind: Average; humidity: Average };
  missingData: string[];
  attribution: { text: string; url: string; licence: string };
}

interface FieldError {
  field: string;
  message: string;
}

const UNREACHABLE = "The averages service can't be reached right now. Please try again in a few minutes.";
const TIME_LIMIT_MS = 20000;

@Component({
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly http = inject(HttpClient);
  private request?: Subscription;

  protected readonly title = signal('Weather');

  protected readonly zip = signal('');
  protected readonly days = signal('');
  protected readonly units = signal<Units>('imperial');

  protected readonly pending = signal(false);
  protected readonly result = signal<AveragesResponse | null>(null);
  protected readonly pageError = signal<string | null>(null);
  protected readonly fieldErrors = signal<Partial<Record<Field, string>>>({});

  protected onText(field: 'zip' | 'days', event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    (field === 'zip' ? this.zip : this.days).set(value);
  }

  protected onUnits(units: Units): void {
    this.units.set(units);
  }

  protected submit(event: Event): void {
    event.preventDefault();
    if (this.pending()) {
      return;
    }
    this.request?.unsubscribe();
    this.result.set(null);
    this.pageError.set(null);
    this.fieldErrors.set({});
    this.pending.set(true);

    const params = new HttpParams().set('zip', this.zip()).set('days', this.days()).set('units', this.units());
    this.request = this.http
      .get<AveragesResponse>('/averages', { params })
      .pipe(timeout(TIME_LIMIT_MS))
      .subscribe({
        next: (body) => {
          this.pending.set(false);
          this.result.set(body);
        },
        error: (err: unknown) => {
          this.pending.set(false);
          this.showError(err);
        },
      });
  }

  protected formatted(average: Average, decimals: number): string {
    if (!average.available || average.value === null) {
      return 'Unavailable';
    }
    return `${average.value.toFixed(decimals)} ${average.unit}`;
  }

  private showError(err: unknown): void {
    const body = err instanceof HttpErrorResponse ? err.error : null;
    const kind = body && typeof body === 'object' ? (body as { error?: unknown }).error : undefined;
    const message = body && typeof body === 'object' ? (body as { message?: unknown }).message : undefined;

    if (err instanceof HttpErrorResponse && err.status === 400 && kind === 'invalid-input') {
      const list = (body as { fieldErrors?: unknown }).fieldErrors;
      if (Array.isArray(list) && list.length > 0) {
        const errors: Partial<Record<Field, string>> = {};
        for (const entry of list as FieldError[]) {
          if (entry.field === 'zip' || entry.field === 'days' || entry.field === 'units') {
            errors[entry.field] = entry.message;
          }
        }
        if (Object.keys(errors).length > 0) {
          this.fieldErrors.set(errors);
          return;
        }
      }
    }
    if (
      err instanceof HttpErrorResponse &&
      typeof message === 'string' &&
      ((err.status === 404 && kind === 'no-data') || (err.status === 503 && kind === 'source-unavailable'))
    ) {
      this.pageError.set(message);
      return;
    }
    this.pageError.set(UNREACHABLE);
  }
}
