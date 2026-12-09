import { ET_TIME_DISPLAY } from '../date/date-format';

export interface ScheduleDay {
  key: string;
  short: string;
  label: string;
}

/** Outlook-style week order (Sunday first). */
export const SCHEDULE_DAYS: readonly ScheduleDay[] = [
  { key: 'Sun', short: 'Su', label: 'Sunday' },
  { key: 'Mon', short: 'Mo', label: 'Monday' },
  { key: 'Tue', short: 'Tu', label: 'Tuesday' },
  { key: 'Wed', short: 'We', label: 'Wednesday' },
  { key: 'Thu', short: 'Th', label: 'Thursday' },
  { key: 'Fri', short: 'Fr', label: 'Friday' },
  { key: 'Sat', short: 'Sa', label: 'Saturday' }
] as const;

export const SCHEDULE_TIME_FORMAT = ET_TIME_DISPLAY;

export interface BatchScheduleValue {
  days: string[];
  startTime: string | null;
  endTime: string | null;
}

const DAY_ALIAS: Record<string, string> = {
  sun: 'Sun',
  sunday: 'Sun',
  su: 'Sun',
  mon: 'Mon',
  monday: 'Mon',
  mo: 'Mon',
  tue: 'Tue',
  tues: 'Tue',
  tuesday: 'Tue',
  tu: 'Tue',
  wed: 'Wed',
  wednesday: 'Wed',
  we: 'Wed',
  thu: 'Thu',
  thur: 'Thu',
  thurs: 'Thu',
  thursday: 'Thu',
  th: 'Thu',
  fri: 'Fri',
  friday: 'Fri',
  fr: 'Fri',
  sat: 'Sat',
  saturday: 'Sat',
  sa: 'Sat'
};

const TIME_24_RE = /^([01]\d|2[0-3]):([0-5]\d)$/;

export function emptySchedule(): BatchScheduleValue {
  return { days: [], startTime: null, endTime: null };
}

export function isValidTime(value: string | null | undefined): boolean {
  return !!value && TIME_24_RE.test(value.trim());
}

export function normalizeTime(value: string | null | undefined): string | null {
  if (!value) {
    return null;
  }
  const trimmed = value.trim();

  const match24 = TIME_24_RE.exec(trimmed);
  if (match24) {
    return `${match24[1]}:${match24[2]}`;
  }

  const matchLoose24 = /^(\d{1,2}):([0-5]\d)$/.exec(trimmed);
  if (matchLoose24) {
    const hour = Number(matchLoose24[1]);
    if (hour >= 0 && hour <= 23) {
      return `${String(hour).padStart(2, '0')}:${matchLoose24[2]}`;
    }
  }

  const match12 = /^(\d{1,2}):([0-5]\d)\s*([AaPp][Mm])$/.exec(trimmed);
  if (match12) {
    let hour = Number(match12[1]);
    const minute = match12[2];
    const meridiem = match12[3].toUpperCase();
    if (hour < 1 || hour > 12) {
      return null;
    }
    if (meridiem === 'AM') {
      hour = hour === 12 ? 0 : hour;
    } else {
      hour = hour === 12 ? 12 : hour + 12;
    }
    return `${String(hour).padStart(2, '0')}:${minute}`;
  }

  return null;
}

/** Canonical storage: `Mon,Wed,Fri 18:00-19:30` */
export function formatSchedule(value: BatchScheduleValue | null | undefined): string | null {
  if (!value) {
    return null;
  }
  const days = orderDays(value.days);
  const start = normalizeTime(value.startTime);
  const end = normalizeTime(value.endTime);
  if (!days.length && !start && !end) {
    return null;
  }
  const dayPart = days.join(',');
  if (start && end) {
    return dayPart ? `${dayPart} ${start}-${end}` : `${start}-${end}`;
  }
  if (start) {
    return dayPart ? `${dayPart} ${start}` : start;
  }
  return dayPart || null;
}

/** Pretty display; keeps unknown legacy text as-is. */
export function displaySchedule(raw: string | null | undefined): string {
  if (!raw || !raw.trim()) {
    return '';
  }
  const parsed = parseSchedule(raw);
  const formatted = formatSchedule(parsed);
  return formatted || raw.trim();
}

export function parseSchedule(raw: string | null | undefined): BatchScheduleValue {
  if (!raw || !raw.trim()) {
    return emptySchedule();
  }

  const text = raw.trim();
  const days = new Set<string>();
  const dayTokenRe =
    /\b(sun(?:day)?|su|mon(?:day)?|mo|tue(?:s(?:day)?)?|tu|wed(?:nesday)?|we|thu(?:r(?:s(?:day)?)?)?|th|fri(?:day)?|fr|sat(?:urday)?|sa)\b/gi;
  let dayMatch: RegExpExecArray | null;
  while ((dayMatch = dayTokenRe.exec(text)) !== null) {
    const key = DAY_ALIAS[dayMatch[1].toLowerCase()];
    if (key) {
      days.add(key);
    }
  }

  let startTime: string | null = null;
  let endTime: string | null = null;

  const range =
    /(\d{1,2}:\d{2})\s*(?:[-–—]|to)\s*(\d{1,2}:\d{2})(?:\s*([AaPp][Mm]))?/i.exec(text);
  if (range) {
    const meridiem = range[3];
    if (meridiem) {
      startTime = normalizeTime(`${range[1]} ${meridiem}`);
      endTime = normalizeTime(`${range[2]} ${meridiem}`);
    } else {
      startTime = normalizeTime(range[1]);
      endTime = normalizeTime(range[2]);
    }
  } else {
    const single12 = /(\d{1,2}:\d{2})\s*([AaPp][Mm])/i.exec(text);
    if (single12) {
      startTime = normalizeTime(`${single12[1]} ${single12[2]}`);
    } else {
      const single24 = /\b([01]?\d|2[0-3]):([0-5]\d)\b/.exec(text);
      if (single24) {
        startTime = normalizeTime(`${single24[1]}:${single24[2]}`);
      }
    }
  }

  return {
    days: orderDays([...days]),
    startTime,
    endTime
  };
}

export function orderDays(days: string[]): string[] {
  const rank = new Map(SCHEDULE_DAYS.map((day, index) => [day.key, index]));
  return [...new Set(days.filter((day) => rank.has(day)))].sort(
    (a, b) => (rank.get(a) ?? 0) - (rank.get(b) ?? 0)
  );
}
