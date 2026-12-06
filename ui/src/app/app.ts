import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';

export type Units = 'imperial' | 'metric';

export interface Average {
  value: number | null;
  unit: string;
}

export interface AveragesResponse {
  zipCode: string;
  units: string;
  startDate: string;
  endDate: string;
  averages: {
    temperature: Average;
    rainfall: Average;
    wind: Average;
    humidity: Average;
  };
  messages: string[];
  attribution: string;
}

interface FieldErrors {
  zip: string | null;
  days: string | null;
  units: string | null;
  form: string | null;
}

const NO_ERRORS: FieldErrors = { zip: null, days: null, units: null, form: null };

export const CANT_FETCH_MESSAGE = "Weather data can't be fetched right now. Please try again later.";
export const NO_DATA_MESSAGE = 'No weather data was found for this location.';

@Component({
  imports: [RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly http = inject(HttpClient);

  protected readonly zip = signal('');
  protected readonly days = signal('');
  protected readonly units = signal<Units>('imperial');

  protected readonly result = signal<AveragesResponse | null>(null);
  protected readonly errors = signal<FieldErrors>(NO_ERRORS);
  protected readonly pageMessage = signal<string | null>(null);

  protected readonly averageRows = [
    { key: 'temperature', label: 'Temperature' },
    { key: 'rainfall', label: 'Rainfall' },
    { key: 'wind', label: 'Wind' },
    { key: 'humidity', label: 'Humidity' },
  ] as const;

  protected onInput(field: 'zip' | 'days', event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    (field === 'zip' ? this.zip : this.days).set(value);
  }

  protected formatAverage(average: Average): string {
    return average.value === null ? 'Unavailable' : `${average.value} ${average.unit}`;
  }

  protected onSubmit(event: Event): void {
    event.preventDefault();
    this.result.set(null);
    this.errors.set(NO_ERRORS);
    this.pageMessage.set(null);

    const params = new HttpParams().set('zip', this.zip()).set('days', this.days()).set('units', this.units());

    this.http.get<AveragesResponse>('/averages', { params }).subscribe({
      next: (body) => this.result.set(body),
      error: (error: HttpErrorResponse) => this.showError(error),
    });
  }

  private showError(error: HttpErrorResponse): void {
    if (error.status === 400) {
      this.errors.set(this.mapProblems(error.error));
    } else if (error.status === 404) {
      this.pageMessage.set(NO_DATA_MESSAGE);
    } else {
      this.pageMessage.set(CANT_FETCH_MESSAGE);
    }
  }

  private mapProblems(body: unknown): FieldErrors {
    const errors: FieldErrors = { ...NO_ERRORS };
    const problems = (body as { problems?: unknown } | null)?.problems;
    if (!Array.isArray(problems)) {
      const message = (body as { message?: unknown } | null)?.message;
      errors.form = typeof message === 'string' ? message : null;
      return errors;
    }
    const other: string[] = [];
    for (const problem of problems.map(String)) {
      if (problem.startsWith('Zip code')) {
        errors.zip = problem;
      } else if (problem.startsWith('Days')) {
        errors.days = problem;
      } else if (problem.startsWith('Units')) {
        errors.units = problem;
      } else {
        other.push(problem);
      }
    }
    errors.form = other.length ? other.join(' ') : null;
    return errors;
  }
}
