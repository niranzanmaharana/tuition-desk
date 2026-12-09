export type DataGridFilterType = 'text' | 'select';
export type DataGridSortDir = 'asc' | 'desc' | null;
export type DataGridSortKind = 'text' | 'number' | 'date';

export interface DataGridColumn<T = unknown> {
  /** Unique column id used for sort/filter and custom cell templates. */
  key: string;
  /** Header label. */
  header: string;
  /** Enable click-to-sort on this column. Default true unless type is actions/serial. */
  sortable?: boolean;
  /** Enable header filter control. Default true unless type is actions/serial. */
  filterable?: boolean;
  filterType?: DataGridFilterType;
  filterOptions?: Array<{ label: string; value: string }>;
  filterPlaceholder?: string;
  /**
   * Value used for filtering and default cell text.
   * Falls back to row[key] when omitted.
   */
  value?: (row: T) => unknown;
  /**
   * Optional value used only for sorting (e.g. ISO date while display is formatted).
   * Falls back to value()/row[key].
   */
  sortValue?: (row: T) => unknown;
  /** Controls sort-menu labels and comparison behavior. Default text. */
  sortKind?: DataGridSortKind;
  /** Optional CSS width (e.g. '8rem', '18%'). */
  width?: string;
  /** Minimum width in px when resizing. Default 80. */
  minWidth?: number;
  align?: 'left' | 'center' | 'right';
  /** Skip sort/filter chrome (e.g. actions / serial / checkbox columns). */
  type?: 'data' | 'actions' | 'serial';
  /** Allow hiding via Columns menu. Default true; actions/serial default false. */
  hideable?: boolean;
  /** Allow horizontal resize. Default true; actions default false. */
  resizable?: boolean;
  /** Extra header/cell class. */
  cellClass?: string;
}

export interface DataGridSortState {
  key: string | null;
  direction: DataGridSortDir;
}
