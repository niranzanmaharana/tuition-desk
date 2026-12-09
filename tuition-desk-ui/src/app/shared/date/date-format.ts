/**
 * Single source of truth for date/time display and API formats.
 * Change these constants to update the whole app.
 */
export const ET_DATE_DISPLAY = 'dd-MM-yyyy';
export const ET_TIME_DISPLAY = 'HH:mm';
export const ET_DATETIME_DISPLAY = `${ET_DATE_DISPLAY} ${ET_TIME_DISPLAY}`;
export const ET_DATE_API = 'yyyy-MM-dd';
export const ET_MONTH_API = 'yyyy-MM';
export const ET_MONTH_LABEL_SHORT = 'MMM yyyy';
export const ET_MONTH_LABEL_LONG = 'MMMM yyyy';
export const ET_DATE_PLACEHOLDER = ET_DATE_DISPLAY;

export function pad2(n: number): string {
  return String(n).padStart(2, '0');
}

/** Format a local Date or parseable date string as API date (yyyy-MM-dd). */
export function toApiDate(date: string | Date | null | undefined): string | null {
  const parsed = parseToLocalDate(date);
  if (!parsed) {
    return null;
  }
  return `${parsed.getFullYear()}-${pad2(parsed.getMonth() + 1)}-${pad2(parsed.getDate())}`;
}

/** Format for UI date display (dd-MM-yyyy). */
export function formatEtDate(value: string | Date | null | undefined): string {
  const date = parseToLocalDate(value);
  if (!date) {
    return '';
  }
  return `${pad2(date.getDate())}-${pad2(date.getMonth() + 1)}-${date.getFullYear()}`;
}

/** Format for UI date+time display (dd-MM-yyyy HH:mm, 24h). */
export function formatEtDateTime(value: string | Date | null | undefined): string {
  const date = parseToLocalDateTime(value);
  if (!date) {
    return '';
  }
  return `${formatEtDate(date)} ${formatEtTime(date)}`;
}

/** Format for UI time display (HH:mm, 24h). */
export function formatEtTime(value: string | Date | null | undefined): string {
  const date = parseToLocalDateTime(value);
  if (!date) {
    return '';
  }
  return `${pad2(date.getHours())}:${pad2(date.getMinutes())}`;
}

/** Parse API ISO date, display date, or Date into a local calendar Date. */
export function parseToLocalDate(value: string | Date | null | undefined): Date | null {
  if (!value) {
    return null;
  }
  if (value instanceof Date) {
    return Number.isNaN(value.getTime()) ? null : value;
  }

  const trimmed = value.trim();
  if (!trimmed) {
    return null;
  }

  const iso = /^(\d{4})-(\d{2})-(\d{2})/.exec(trimmed);
  if (iso) {
    return new Date(Number(iso[1]), Number(iso[2]) - 1, Number(iso[3]));
  }

  const display = /^(\d{2})-(\d{2})-(\d{4})$/.exec(trimmed);
  if (display) {
    return new Date(Number(display[3]), Number(display[2]) - 1, Number(display[1]));
  }

  const slash = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(trimmed);
  if (slash) {
    return new Date(Number(slash[3]), Number(slash[2]) - 1, Number(slash[1]));
  }

  return null;
}

/** Parse ISO datetime / date strings into a local Date for display. */
export function parseToLocalDateTime(value: string | Date | null | undefined): Date | null {
  if (!value) {
    return null;
  }
  if (value instanceof Date) {
    return Number.isNaN(value.getTime()) ? null : value;
  }

  const trimmed = value.trim();
  if (!trimmed) {
    return null;
  }

  const isoDt = /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::(\d{2}))?/.exec(trimmed);
  if (isoDt) {
    if (trimmed.endsWith('Z') || /[+-]\d{2}:?\d{2}$/.test(trimmed)) {
      const parsed = new Date(trimmed);
      return Number.isNaN(parsed.getTime()) ? null : parsed;
    }
    return new Date(
      Number(isoDt[1]),
      Number(isoDt[2]) - 1,
      Number(isoDt[3]),
      Number(isoDt[4]),
      Number(isoDt[5]),
      isoDt[6] ? Number(isoDt[6]) : 0
    );
  }

  return parseToLocalDate(trimmed);
}
