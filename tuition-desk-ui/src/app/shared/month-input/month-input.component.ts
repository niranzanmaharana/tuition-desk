import { Component, Input, OnDestroy, ViewChild, forwardRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ControlValueAccessor,
  FormControl,
  NG_VALUE_ACCESSOR,
  ReactiveFormsModule
} from '@angular/forms';
import { MAT_DATE_FORMATS, MatDateFormats } from '@angular/material/core';
import { MatDatepicker, MatDatepickerModule } from '@angular/material/datepicker';
import { MatInputModule } from '@angular/material/input';
import { Subscription } from 'rxjs';

const ET_MONTH_DATE_FORMATS: MatDateFormats = {
  parse: {
    dateInput: { year: 'numeric', month: 'short' }
  },
  display: {
    dateInput: { year: 'numeric', month: 'short' },
    monthYearLabel: { year: 'numeric', month: 'short' },
    dateA11yLabel: { year: 'numeric', month: 'long' },
    monthYearA11yLabel: { year: 'numeric', month: 'long' }
  }
};

@Component({
  selector: 'app-month-input',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDatepickerModule, MatInputModule],
  templateUrl: './month-input.component.html',
  styleUrl: './month-input.component.css',
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => MonthInputComponent),
      multi: true
    },
    { provide: MAT_DATE_FORMATS, useValue: ET_MONTH_DATE_FORMATS }
  ]
})
export class MonthInputComponent implements ControlValueAccessor, OnDestroy {
  @Input() id = '';
  @Input() placeholder = 'Select month';
  @Input() size: 'md' | 'sm' = 'md';

  @ViewChild('picker') picker!: MatDatepicker<Date>;

  readonly monthControl = new FormControl<Date | null>(null);
  private sub: Subscription;
  private onChange: (value: string | null) => void = () => {};
  private onTouched: () => void = () => {};

  constructor() {
    this.sub = this.monthControl.valueChanges.subscribe((date) => {
      this.onChange(this.toYearMonth(date));
    });
  }

  ngOnDestroy(): void {
    this.sub.unsubscribe();
  }

  writeValue(value: string | Date | null): void {
    const next = this.parseValue(value);
    if (this.toYearMonth(this.monthControl.value) !== this.toYearMonth(next)) {
      this.monthControl.setValue(next, { emitEvent: false });
    }
  }

  registerOnChange(fn: (value: string | null) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    if (isDisabled) {
      this.monthControl.disable({ emitEvent: false });
    } else {
      this.monthControl.enable({ emitEvent: false });
    }
  }

  markTouched(): void {
    this.onTouched();
  }

  chosenMonthHandler(normalizedMonth: Date, datepicker: MatDatepicker<Date>): void {
    const next = new Date(normalizedMonth.getFullYear(), normalizedMonth.getMonth(), 1);
    this.monthControl.setValue(next);
    this.onTouched();
    datepicker.close();
  }

  private parseValue(value: string | Date | null | undefined): Date | null {
    if (!value) {
      return null;
    }
    if (value instanceof Date) {
      return Number.isNaN(value.getTime())
        ? null
        : new Date(value.getFullYear(), value.getMonth(), 1);
    }
    const match = /^(\d{4})-(\d{2})(?:-\d{2})?$/.exec(value.trim());
    if (!match) {
      return null;
    }
    return new Date(Number(match[1]), Number(match[2]) - 1, 1);
  }

  private toYearMonth(date: Date | null): string | null {
    if (!date || Number.isNaN(date.getTime())) {
      return null;
    }
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    return `${y}-${m}`;
  }
}
