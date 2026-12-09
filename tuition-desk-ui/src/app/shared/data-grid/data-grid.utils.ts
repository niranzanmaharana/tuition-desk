import { DataGridColumn, DataGridSortDir, DataGridSortKind } from './data-grid.types';

export function readCellValue<T>(row: T, column: DataGridColumn<T>): unknown {
  if (column.value) {
    return column.value(row);
  }
  if (row && typeof row === 'object' && column.key in (row as object)) {
    return (row as Record<string, unknown>)[column.key];
  }
  return null;
}

export function readSortValue<T>(row: T, column: DataGridColumn<T>): unknown {
  if (column.sortValue) {
    return column.sortValue(row);
  }
  return readCellValue(row, column);
}

export function cellText(value: unknown): string {
  if (value == null) {
    return '';
  }
  if (typeof value === 'string') {
    return value;
  }
  if (typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }
  if (value instanceof Date) {
    return value.toISOString();
  }
  return String(value);
}

function toSortableNumber(value: unknown): number | null {
  if (typeof value === 'number' && Number.isFinite(value)) {
    return value;
  }
  if (typeof value === 'string' && value.trim()) {
    const parsed = Number(value.replace(/[^\d.-]/g, ''));
    return Number.isFinite(parsed) ? parsed : null;
  }
  return null;
}

function toSortableTime(value: unknown): number | null {
  if (value instanceof Date) {
    const time = value.getTime();
    return Number.isNaN(time) ? null : time;
  }
  if (typeof value === 'number' && Number.isFinite(value)) {
    return value;
  }
  if (typeof value === 'string' && value.trim()) {
    const time = Date.parse(value);
    return Number.isNaN(time) ? null : time;
  }
  return null;
}

export function compareValues(
  a: unknown,
  b: unknown,
  direction: Exclude<DataGridSortDir, null>,
  sortKind: DataGridSortKind = 'text'
): number {
  const emptyA = a == null || a === '';
  const emptyB = b == null || b === '';
  if (emptyA && emptyB) {
    return 0;
  }
  if (emptyA) {
    return 1;
  }
  if (emptyB) {
    return -1;
  }

  let result = 0;
  if (sortKind === 'number') {
    const numA = toSortableNumber(a);
    const numB = toSortableNumber(b);
    if (numA != null && numB != null) {
      result = numA - numB;
    } else {
      result = cellText(a).localeCompare(cellText(b), undefined, {
        numeric: true,
        sensitivity: 'base'
      });
    }
  } else if (sortKind === 'date') {
    const timeA = toSortableTime(a);
    const timeB = toSortableTime(b);
    if (timeA != null && timeB != null) {
      result = timeA - timeB;
    } else {
      result = cellText(a).localeCompare(cellText(b), undefined, {
        numeric: true,
        sensitivity: 'base'
      });
    }
  } else if (typeof a === 'number' && typeof b === 'number') {
    result = a - b;
  } else if (typeof a === 'boolean' && typeof b === 'boolean') {
    result = Number(a) - Number(b);
  } else {
    result = cellText(a).localeCompare(cellText(b), undefined, {
      numeric: true,
      sensitivity: 'base'
    });
  }
  return direction === 'asc' ? result : -result;
}

export function matchesFilter(
  value: unknown,
  filter: string,
  filterType: 'text' | 'select' = 'text'
): boolean {
  const needle = filter.trim();
  if (!needle) {
    return true;
  }
  const haystack = cellText(value).trim();
  if (filterType === 'select') {
    return haystack.toLowerCase() === needle.toLowerCase();
  }
  return haystack.toLowerCase().includes(needle.toLowerCase());
}

export function sortLabels(sortKind: DataGridSortKind = 'text'): { asc: string; desc: string } {
  switch (sortKind) {
    case 'number':
      return { asc: 'Sort low → high', desc: 'Sort high → low' };
    case 'date':
      return { asc: 'Sort oldest → newest', desc: 'Sort newest → oldest' };
    default:
      return { asc: 'Sort A → Z', desc: 'Sort Z → A' };
  }
}
