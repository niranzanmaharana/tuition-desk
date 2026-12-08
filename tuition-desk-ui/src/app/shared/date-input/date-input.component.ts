import { Component, Input, OnDestroy, forwardRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ControlValueAccessor,
  FormControl,
  NG_VALUE_ACCESSOR,
  ReactiveFormsModule
} from '@angular/forms';
import { DateAdapter, MAT_DATE_FORMATS } from '@angular/material/core';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatInputModule } from '@angular/material/input';
import { Subscription } from 'rxjs';
import { EtDateAdapter, ET_MAT_DATE_FORMATS } from '../date/et-date-adapter';
import { ET_DATE_PLACEHOLDER, parseToLocalDate, toApiDate } from '../date/date-format';

@Component({
  selector: 'app-date-input',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDatepickerModule, MatInputModule],
  templateUrl: './date-input.component.html',
  styleUrl: './date-input.component.css',
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => DateInputComponent),
      multi: true
    },
    { provide: DateAdapter, useClass: EtDateAdapter },
    { provide: MAT_DATE_FORMATS, useValue: ET_MAT_DATE_FORMATS }
  ]
})
export class DateInputComponent implements ControlValueAccessor, OnDestroy {
  @Input() id = '';
  @Input() placeholder = ET_DATE_PLACEHOLDER;
  @Input() size: 'md' | 'sm' = 'md';
  @Input() max: Date | null = null;
  @Input() min: Date | null = null;

  readonly dateControl = new FormControl<Date | null>(null);
  private sub: Subscription;
  private onChange: (value: string | null) => void = () => {};
  private onTouched: () => void = () => {};

  constructor() {
    this.sub = this.dateControl.valueChanges.subscribe((date) => {
      this.onChange(toApiDate(date));
    });
  }

  ngOnDestroy(): void {
    this.sub.unsubscribe();
  }

  writeValue(value: string | Date | null): void {
    const next = parseToLocalDate(value);
    if (toApiDate(this.dateControl.value) !== toApiDate(next)) {
      this.dateControl.setValue(next, { emitEvent: false });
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
      this.dateControl.disable({ emitEvent: false });
    } else {
      this.dateControl.enable({ emitEvent: false });
    }
  }

  markTouched(): void {
    this.onTouched();
  }
}
