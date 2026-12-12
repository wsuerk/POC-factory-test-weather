import { Component, computed, input } from '@angular/core';
import { AverageValuePipe } from './average-value.pipe';
import { AveragesResult } from './averages.model';

type Measurement = keyof AveragesResult['averages'];

/** Each measurement in the order shown, with its label and how many decimals its value keeps. */
const MEASUREMENTS: readonly { key: Measurement; label: string; decimals: number }[] = [
  { key: 'temperature', label: 'Temperature', decimals: 1 },
  { key: 'rainfall', label: 'Rainfall', decimals: 2 },
  { key: 'wind', label: 'Wind', decimals: 1 },
  { key: 'humidity', label: 'Humidity', decimals: 1 },
];

/** Shows one answer from the Averages API: the period, the four averages, any missing-data note and the credit. */
@Component({
  selector: 'app-averages-results',
  imports: [AverageValuePipe],
  templateUrl: './averages-results.html',
})
export class AveragesResults {
  readonly result = input.required<AveragesResult>();

  protected readonly rows = computed(() => {
    const averages = this.result().averages;
    return MEASUREMENTS.map((measurement) => ({ ...measurement, average: averages[measurement.key] }));
  });
}
