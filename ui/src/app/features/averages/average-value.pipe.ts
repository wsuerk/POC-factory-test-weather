import { Pipe, PipeTransform } from '@angular/core';
import { Average } from './averages.model';

export const NOT_AVAILABLE = 'Not available';

/** Shows an average as its value to a fixed number of decimals and the API's unit, or 'Not available'. */
@Pipe({ name: 'averageValue' })
export class AverageValuePipe implements PipeTransform {
  transform(average: Average, decimals: number): string {
    if (!average.available || average.value === null) {
      return NOT_AVAILABLE;
    }
    return `${average.value.toFixed(decimals)} ${average.unit}`;
  }
}
