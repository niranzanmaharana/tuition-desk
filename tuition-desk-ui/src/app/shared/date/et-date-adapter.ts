import { Injectable } from '@angular/core';
import { NativeDateAdapter, MatDateFormats } from '@angular/material/core';
import {
  ET_DATE_DISPLAY,
  ET_DATETIME_DISPLAY,
  ET_MONTH_LABEL_LONG,
  ET_MONTH_LABEL_SHORT,
  ET_TIME_DISPLAY,
  formatEtDate,
  formatEtDateTime,
  parseToLocalDate
} from './date-format';

/** Material formats wired to shared ET_* constants. */
export const ET_MAT_DATE_FORMATS: MatDateFormats = {
  parse: {
    dateInput: ET_DATE_DISPLAY
  },
  display: {
    dateInput: ET_DATE_DISPLAY,
    monthYearLabel: ET_MONTH_LABEL_SHORT,
    dateA11yLabel: ET_DATE_DISPLAY,
    monthYearA11yLabel: ET_MONTH_LABEL_LONG
  }
};

@Injectable()
export class EtDateAdapter extends NativeDateAdapter {
  override parse(value: unknown): Date | null {
    if (value == null || value === '') {
      return null;
    }
    if (value instanceof Date) {
      return Number.isNaN(value.getTime()) ? null : value;
    }
    if (typeof value === 'string') {
      return parseToLocalDate(value);
    }
    return super.parse(value as string);
  }

  override format(date: Date, displayFormat: unknown): string {
    if (!date || Number.isNaN(date.getTime())) {
      return '';
    }
    if (displayFormat === ET_DATE_DISPLAY) {
      return formatEtDate(date);
    }
    if (displayFormat === ET_DATETIME_DISPLAY) {
      return formatEtDateTime(date);
    }
    if (displayFormat === ET_MONTH_LABEL_SHORT) {
      return date.toLocaleDateString('en-GB', { month: 'short', year: 'numeric' });
    }
    if (displayFormat === ET_MONTH_LABEL_LONG) {
      return date.toLocaleDateString('en-GB', { month: 'long', year: 'numeric' });
    }
    if (typeof displayFormat === 'string' && displayFormat.includes(ET_TIME_DISPLAY)) {
      return formatEtDateTime(date);
    }
    return formatEtDate(date);
  }
}
