import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Subject, catchError, map, of, switchMap } from 'rxjs';
import { toAveragesError } from './averages-error';
import { AveragesResults } from './averages-results';
import { AveragesError, AveragesQuery, AveragesResult } from './averages.model';
import { AveragesService } from './averages.service';

type Outcome = { result: AveragesResult; error: null } | { result: null; error: AveragesError };

/** The averages page: enter a zip, days and units, and see the Averages API's answer for the latest submit. */
@Component({
  selector: 'app-averages-page',
  imports: [ReactiveFormsModule, AveragesResults],
  templateUrl: './averages-page.html',
})
export class AveragesPage {
  private readonly averages = inject(AveragesService);
  private readonly submits = new Subject<AveragesQuery>();

  protected readonly form = inject(NonNullableFormBuilder).group({ zip: '', days: '', units: 'imperial' });
  protected readonly fetching = signal(false);
  protected readonly result = signal<AveragesResult | null>(null);
  protected readonly error = signal<AveragesError | null>(null);

  constructor() {
    this.submits
      .pipe(
        switchMap((query) => this.fetch(query)),
        takeUntilDestroyed(),
      )
      .subscribe((outcome) => {
        this.fetching.set(false);
        this.result.set(outcome.result);
        this.error.set(outcome.error);
      });
  }

  submit(): void {
    this.result.set(null);
    this.error.set(null);
    this.fetching.set(true);
    this.submits.next(this.form.getRawValue());
  }

  private fetch(query: AveragesQuery) {
    return this.averages.get(query).pipe(
      map((result): Outcome => ({ result, error: null })),
      catchError((error: unknown) => of<Outcome>({ result: null, error: toAveragesError(error) })),
    );
  }
}
