import { Component, Input, forwardRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import {
  BatchScheduleValue,
  SCHEDULE_DAYS,
  SCHEDULE_TIME_FORMAT,
  formatSchedule,
  normalizeTime,
  orderDays,
  parseSchedule
} from './schedule-format';

@Component({
  selector: 'app-schedule-input',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './schedule-input.component.html',
  styleUrl: './schedule-input.component.css',
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => ScheduleInputComponent),
      multi: true
    }
  ]
})
export class ScheduleInputComponent implements ControlValueAccessor {
  @Input() id = 'schedule';

  readonly days = SCHEDULE_DAYS;
  readonly timeFormat = SCHEDULE_TIME_FORMAT;

  selectedDays = new Set<string>();
  startTime = '';
  endTime = '';
  disabled = false;

  private onChange: (value: string | null) => void = () => {};
  private onTouched: () => void = () => {};

  writeValue(value: string | null): void {
    const parsed = parseSchedule(value);
    this.selectedDays = new Set(parsed.days);
    this.startTime = parsed.startTime || '';
    this.endTime = parsed.endTime || '';
  }

  registerOnChange(fn: (value: string | null) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.disabled = isDisabled;
  }

  isSelected(dayKey: string): boolean {
    return this.selectedDays.has(dayKey);
  }

  toggleDay(dayKey: string): void {
    if (this.disabled) {
      return;
    }
    if (this.selectedDays.has(dayKey)) {
      this.selectedDays.delete(dayKey);
    } else {
      this.selectedDays.add(dayKey);
    }
    this.emit();
  }

  onStartTimeChange(event: Event): void {
    this.startTime = (event.target as HTMLInputElement).value || '';
    this.emit();
  }

  onEndTimeChange(event: Event): void {
    this.endTime = (event.target as HTMLInputElement).value || '';
    this.emit();
  }

  markTouched(): void {
    this.onTouched();
  }

  summary(): string {
    return formatSchedule(this.currentValue()) || 'No schedule selected';
  }

  private emit(): void {
    this.onChange(formatSchedule(this.currentValue()));
  }

  private currentValue(): BatchScheduleValue {
    return {
      days: orderDays([...this.selectedDays]),
      startTime: normalizeTime(this.startTime),
      endTime: normalizeTime(this.endTime)
    };
  }
}
