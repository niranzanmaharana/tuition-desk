import { Pipe, PipeTransform } from '@angular/core';
import { displaySchedule } from './schedule-format';

@Pipe({
  name: 'etSchedule',
  standalone: true,
  pure: true
})
export class EtSchedulePipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return displaySchedule(value);
  }
}
