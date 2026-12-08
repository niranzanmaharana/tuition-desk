import { Pipe, PipeTransform } from '@angular/core';
import { formatEtDate, formatEtDateTime, formatEtTime } from './date-format';

export type EtDatePipeMode = 'date' | 'datetime' | 'time';

@Pipe({
  name: 'etDate',
  standalone: true,
  pure: true
})
export class EtDatePipe implements PipeTransform {
  transform(value: string | Date | null | undefined, mode: EtDatePipeMode = 'date'): string {
    if (value == null || value === '') {
      return '';
    }
    switch (mode) {
      case 'datetime':
        return formatEtDateTime(value);
      case 'time':
        return formatEtTime(value);
      case 'date':
      default:
        return formatEtDate(value);
    }
  }
}
