import {
  AfterContentInit,
  AfterViewInit,
  Component,
  ContentChild,
  ContentChildren,
  ElementRef,
  EventEmitter,
  HostBinding,
  HostListener,
  Input,
  NgZone,
  OnChanges,
  OnDestroy,
  Output,
  QueryList,
  SimpleChanges,
  TemplateRef,
  ViewChild,
  inject
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CdkOverlayOrigin, ConnectedPosition, OverlayModule } from '@angular/cdk/overlay';
import { DataGridCellDirective } from './data-grid-cell.directive';
import { DataGridContextMenuDirective } from './data-grid-context-menu.directive';
import { DataGridColumn, DataGridSortDir, DataGridSortState } from './data-grid.types';
import {
  cellText,
  compareValues,
  matchesFilter,
  readCellValue,
  readSortValue,
  sortLabels
} from './data-grid.utils';
import { OverflowTitleDirective } from './overflow-title.directive';

interface ColumnResizeSession {
  key: string;
  startX: number;
  startWidth: number;
  minWidth: number;
}

@Component({
  selector: 'app-data-grid',
  standalone: true,
  imports: [CommonModule, FormsModule, OverlayModule, OverflowTitleDirective],
  templateUrl: './data-grid.component.html',
  styleUrl: './data-grid.component.css'
})
export class DataGridComponent<T = unknown>
  implements OnChanges, AfterContentInit, AfterViewInit, OnDestroy
{
  @Input({ required: true }) rows: T[] = [];
  @Input({ required: true }) columns: DataGridColumn<T>[] = [];
  @Input() trackByKey: keyof T | string = 'id';
  @Input() emptyMessage = 'No records to display.';
  @Input() hasMore = false;
  @Input() loadingMore = false;
  @Input() loading = false;
  @Input() showFooterStatus = true;
  /** Footer “Showing …” label. When empty, falls back to visible/loaded counts. */
  @Input() showingLabel: string | null = null;
  /** When true, Columns control renders in the grid toolbar. Prefer embedding `columnPickerTpl` beside page-size instead. */
  @Input() showColumnPicker = false;
  /** Prepend a 1-based serial number column for the currently visible rows. */
  @Input() showSerialNumber = true;
  readonly serialColumnWidthPx = 64;
  readonly rowMenuColumnWidthPx = 44;

  @Output() loadMore = new EventEmitter<void>();
  @Output() viewChange = new EventEmitter<{ visible: number; loaded: number; filtered: boolean }>();

  @ViewChild('columnPickerTpl', { static: true }) columnPickerTpl!: TemplateRef<unknown>;
  @ContentChildren(DataGridCellDirective) cellTemplates!: QueryList<DataGridCellDirective>;
  @ContentChild(DataGridContextMenuDirective) contextMenuDir?: DataGridContextMenuDirective;

  private readonly zone = inject(NgZone);
  private gridScrollerEl: HTMLElement | null = null;
  private readonly onScrollerWheelBound = (event: WheelEvent) => this.onScrollerWheel(event);
  private compactMedia?: MediaQueryList;
  private readonly onCompactMediaBound = (event: MediaQueryListEvent) => this.setCompactLayout(event.matches);

  /** Card/stacked layout for narrow viewports. */
  compactLayout =
    typeof window !== 'undefined' &&
    typeof window.matchMedia === 'function' &&
    window.matchMedia('(max-width: 768px)').matches;

  @HostBinding('class.is-compact')
  get hostCompact(): boolean {
    return this.compactLayout;
  }

  @ViewChild('gridScroller')
  set gridScroller(ref: ElementRef<HTMLElement> | undefined) {
    this.detachScrollerWheel();
    this.gridScrollerEl = ref?.nativeElement ?? null;
    this.attachScrollerWheel();
  }

  visibleRows: T[] = [];
  visibleColumns: DataGridColumn<T>[] = [];
  sort: DataGridSortState = { key: null, direction: null };
  filters: Record<string, string> = {};
  columnWidths: Record<string, number> = {};
  openFilterKey: string | null = null;
  filterDraft = '';
  columnsMenuOpen = false;
  resizing = false;
  contextMenuOpen = false;
  contextRow: T | null = null;
  rowMenuOrigin: CdkOverlayOrigin | null = null;

  readonly filterPositions: ConnectedPosition[] = [
    { originX: 'end', originY: 'bottom', overlayX: 'end', overlayY: 'top', offsetY: 6 },
    { originX: 'start', originY: 'bottom', overlayX: 'start', overlayY: 'top', offsetY: 6 },
    { originX: 'end', originY: 'top', overlayX: 'end', overlayY: 'bottom', offsetY: -6 },
    { originX: 'start', originY: 'top', overlayX: 'start', overlayY: 'bottom', offsetY: -6 }
  ];

  readonly columnsMenuPositions: ConnectedPosition[] = [
    { originX: 'end', originY: 'bottom', overlayX: 'end', overlayY: 'top', offsetY: 6 },
    { originX: 'end', originY: 'top', overlayX: 'end', overlayY: 'bottom', offsetY: -6 }
  ];

  readonly rowMenuPositions: ConnectedPosition[] = [
    { originX: 'start', originY: 'bottom', overlayX: 'start', overlayY: 'top', offsetY: 6 },
    { originX: 'start', originY: 'top', overlayX: 'start', overlayY: 'bottom', offsetY: -6 },
    { originX: 'end', originY: 'bottom', overlayX: 'end', overlayY: 'top', offsetY: 6 },
    { originX: 'end', originY: 'top', overlayX: 'end', overlayY: 'bottom', offsetY: -6 }
  ];

  private templateMap = new Map<string, TemplateRef<unknown>>();
  private hiddenKeys = new Set<string>();
  private resizeSession: ColumnResizeSession | null = null;

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['columns']) {
      this.syncColumnState();
      this.pruneFilters();
      if (this.openFilterKey && !this.columns.some((column) => column.key === this.openFilterKey)) {
        this.closeFilterPanel();
      }
    }
    if (changes['rows'] || changes['columns']) {
      this.refreshView();
    }
  }

  ngAfterContentInit(): void {
    this.rebuildTemplates();
    this.cellTemplates.changes.subscribe(() => this.rebuildTemplates());
    this.rebuildVisibleColumns();
  }

  ngAfterViewInit(): void {
    this.attachScrollerWheel();
    this.initCompactLayoutWatcher();
  }

  ngOnDestroy(): void {
    this.detachScrollerWheel();
    this.detachCompactLayoutWatcher();
    this.endResize();
    this.closeContextMenu();
  }

  get contextMenuTpl(): TemplateRef<unknown> | null {
    return this.contextMenuDir?.template ?? null;
  }

  get hasContextMenu(): boolean {
    return !!this.contextMenuTpl;
  }

  resolvedShowingLabel(): string {
    const custom = (this.showingLabel || '').trim();
    if (custom) {
      return custom;
    }
    const visible = this.visibleRows.length;
    const loaded = (this.rows || []).length;
    return `Showing ${visible} of ${loaded}`;
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.closeFilterPanel();
    this.columnsMenuOpen = false;
    this.closeContextMenu();
    this.endResize();
  }

  @HostListener('document:mousemove', ['$event'])
  onDocumentMouseMove(event: MouseEvent): void {
    if (!this.resizeSession) {
      return;
    }
    event.preventDefault();
    const delta = event.clientX - this.resizeSession.startX;
    const next = Math.max(this.resizeSession.minWidth, this.resizeSession.startWidth + delta);
    this.columnWidths = { ...this.columnWidths, [this.resizeSession.key]: next };
  }

  @HostListener('document:mouseup')
  onDocumentMouseUp(): void {
    this.endResize();
  }

  isSortable(column: DataGridColumn<T>): boolean {
    if (column.type === 'actions' || column.type === 'serial') {
      return false;
    }
    return column.sortable !== false;
  }

  isFilterable(column: DataGridColumn<T>): boolean {
    if (column.type === 'actions' || column.type === 'serial') {
      return false;
    }
    return column.filterable !== false;
  }

  sortMenuLabels(column: DataGridColumn<T>): { asc: string; desc: string } {
    return sortLabels(column.sortKind || 'text');
  }

  isHideable(column: DataGridColumn<T>): boolean {
    if (column.hideable != null) {
      return column.hideable;
    }
    return column.type !== 'actions' && column.type !== 'serial';
  }

  /** Columns shown in the Columns menu — skip locked/system cols (select, actions, empty headers). */
  get pickableColumns(): DataGridColumn<T>[] {
    return this.columns.filter(
      (column) => this.isHideable(column) && !!column.header?.trim()
    );
  }

  isResizable(column: DataGridColumn<T>): boolean {
    if (column.resizable != null) {
      return column.resizable;
    }
    return column.type !== 'actions' && column.type !== 'serial';
  }

  serialNumber(index: number): number {
    return index + 1;
  }

  colSpan(): number {
    return (
      this.visibleColumns.length +
      (this.showSerialNumber ? 1 : 0) +
      (this.hasContextMenu ? 1 : 0)
    );
  }

  isColumnVisible(column: DataGridColumn<T>): boolean {
    return !this.hiddenKeys.has(column.key);
  }

  sortDirection(column: DataGridColumn<T>): DataGridSortDir {
    return this.sort.key === column.key ? this.sort.direction : null;
  }

  /** Preferred/base width used for layout; columns grow beyond this to fill the grid. */
  columnWidthPx(column: DataGridColumn<T>): number {
    return this.resolvedColumnWidth(column);
  }

  /** Minimum table width from visible columns — table still stretches to 100% when smaller. */
  preferredTableWidthPx(): number {
    const total = this.visibleColumns.reduce(
      (sum, column) => sum + this.resolvedColumnWidth(column),
      0
    );
    const serial = this.showSerialNumber ? this.serialColumnWidthPx : 0;
    const menu = this.hasContextMenu ? this.rowMenuColumnWidthPx : 0;
    return Math.max(total + serial + menu, 320);
  }

  private resolvedColumnWidth(column: DataGridColumn<T>): number {
    if (this.columnWidths[column.key] != null) {
      return this.columnWidths[column.key];
    }
    return this.defaultColumnWidth(column);
  }

  private defaultColumnWidth(column: DataGridColumn<T>): number {
    const parsed = this.parseWidthPx(column.width);
    if (column.type === 'actions') {
      return Math.max(parsed ?? 148, column.minWidth ?? 148);
    }
    const floor = column.minWidth ?? 160;
    return Math.max(parsed ?? 180, floor);
  }

  toggleSort(column: DataGridColumn<T>, event?: Event): void {
    event?.stopPropagation();
    if (!this.isSortable(column)) {
      return;
    }
    if (this.sort.key !== column.key) {
      this.sort = { key: column.key, direction: 'asc' };
    } else if (this.sort.direction === 'asc') {
      this.sort = { key: column.key, direction: 'desc' };
    } else if (this.sort.direction === 'desc') {
      this.sort = { key: null, direction: null };
    } else {
      this.sort = { key: column.key, direction: 'asc' };
    }
    this.refreshView();
  }

  setSort(column: DataGridColumn<T>, direction: 'asc' | 'desc', event?: Event): void {
    event?.stopPropagation();
    if (!this.isSortable(column)) {
      return;
    }
    this.sort = { key: column.key, direction };
    this.refreshView();
  }

  clearSort(column?: DataGridColumn<T>, event?: Event): void {
    event?.stopPropagation();
    if (column && this.sort.key !== column.key) {
      return;
    }
    this.sort = { key: null, direction: null };
    this.refreshView();
  }

  toggleFilterPanel(column: DataGridColumn<T>, event: Event): void {
    event.stopPropagation();
    this.columnsMenuOpen = false;
    if (!this.isFilterable(column) && !this.isSortable(column)) {
      return;
    }
    if (this.openFilterKey === column.key) {
      this.closeFilterPanel();
      return;
    }
    this.openFilterKey = column.key;
    this.filterDraft = this.filters[column.key] || '';
  }

  closeFilterPanel(): void {
    this.openFilterKey = null;
    this.filterDraft = '';
  }

  isFilterOpen(column: DataGridColumn<T>): boolean {
    return this.openFilterKey === column.key;
  }

  hasColumnFilter(column: DataGridColumn<T>): boolean {
    return !!this.filters[column.key]?.trim();
  }

  applyColumnFilter(column: DataGridColumn<T>, event?: Event): void {
    event?.stopPropagation();
    const value = this.filterDraft.trim();
    if (value) {
      this.filters = { ...this.filters, [column.key]: value };
    } else {
      const next = { ...this.filters };
      delete next[column.key];
      this.filters = next;
    }
    this.refreshView();
    this.closeFilterPanel();
  }

  clearColumnFilter(column: DataGridColumn<T>, event?: Event): void {
    event?.stopPropagation();
    this.filterDraft = '';
    if (!(column.key in this.filters) || !this.filters[column.key]) {
      return;
    }
    const next = { ...this.filters };
    delete next[column.key];
    this.filters = next;
    this.refreshView();
  }

  clearFilters(): void {
    this.filters = {};
    this.closeFilterPanel();
    this.refreshView();
  }

  hasActiveFilters(): boolean {
    return Object.values(this.filters).some((value) => !!value?.trim());
  }

  toggleColumnsMenu(event?: Event): void {
    event?.stopPropagation();
    this.closeFilterPanel();
    this.columnsMenuOpen = !this.columnsMenuOpen;
  }

  closeColumnsMenu(): void {
    this.columnsMenuOpen = false;
  }

  toggleColumnVisibility(column: DataGridColumn<T>, event?: Event): void {
    event?.stopPropagation();
    if (!this.isHideable(column)) {
      return;
    }
    if (this.hiddenKeys.has(column.key)) {
      this.hiddenKeys.delete(column.key);
    } else {
      const remaining = this.columns.filter(
        (item) => item.key !== column.key && !this.hiddenKeys.has(item.key)
      );
      if (remaining.length === 0) {
        return;
      }
      this.hiddenKeys.add(column.key);
      if (this.openFilterKey === column.key) {
        this.closeFilterPanel();
      }
    }
    this.rebuildVisibleColumns();
  }

  showAllColumns(event?: Event): void {
    event?.stopPropagation();
    this.hiddenKeys.clear();
    this.rebuildVisibleColumns();
  }

  startResize(column: DataGridColumn<T>, event: MouseEvent): void {
    if (!this.isResizable(column)) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    this.closeFilterPanel();
    this.columnsMenuOpen = false;

    const startWidth = this.resolvedColumnWidth(column);

    this.resizing = true;
    this.resizeSession = {
      key: column.key,
      startX: event.clientX,
      startWidth,
      minWidth: column.minWidth ?? 120
    };
    this.columnWidths = { ...this.columnWidths, [column.key]: startWidth };
  }

  cellTemplate(columnKey: string): TemplateRef<unknown> | null {
    return this.templateMap.get(columnKey) ?? null;
  }

  displayValue(row: T, column: DataGridColumn<T>): string {
    const text = cellText(readCellValue(row, column)).trim();
    return text || '—';
  }

  trackRow = (_: number, row: T): unknown => {
    if (row && typeof row === 'object' && this.trackByKey in (row as object)) {
      return (row as Record<string, unknown>)[this.trackByKey as string];
    }
    return row;
  };

  trackColumn = (_: number, column: DataGridColumn<T>): string => column.key;

  onLoadMore(): void {
    this.loadMore.emit();
  }

  toggleRowMenu(event: MouseEvent, row: T, origin: CdkOverlayOrigin): void {
    if (!this.hasContextMenu) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    if (this.contextMenuOpen && this.contextRow === row) {
      this.closeContextMenu();
      return;
    }
    this.closeFilterPanel();
    this.columnsMenuOpen = false;
    this.contextRow = row;
    this.rowMenuOrigin = origin;
    this.contextMenuOpen = true;
  }

  isContextRow(row: T): boolean {
    return this.contextMenuOpen && this.contextRow === row;
  }

  closeContextMenu(): void {
    this.contextMenuOpen = false;
    this.contextRow = null;
    this.rowMenuOrigin = null;
  }

  onContextMenuClick(event: MouseEvent): void {
    event.stopPropagation();
    const target = event.target as HTMLElement | null;
    if (!target) {
      return;
    }
    const item = target.closest('a, button');
    if (item && !(item as HTMLButtonElement).disabled) {
      setTimeout(() => this.closeContextMenu(), 0);
    }
  }

  /**
   * When the grid scroller is already at the top/bottom, forward the wheel
   * to the nearest scrollable parent so the page can continue scrolling.
   */
  private initCompactLayoutWatcher(): void {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return;
    }
    this.compactMedia = window.matchMedia('(max-width: 768px)');
    this.setCompactLayout(this.compactMedia.matches);
    if (typeof this.compactMedia.addEventListener === 'function') {
      this.compactMedia.addEventListener('change', this.onCompactMediaBound);
    } else {
      // Safari < 14
      this.compactMedia.addListener(this.onCompactMediaBound);
    }
  }

  private detachCompactLayoutWatcher(): void {
    if (!this.compactMedia) {
      return;
    }
    if (typeof this.compactMedia.removeEventListener === 'function') {
      this.compactMedia.removeEventListener('change', this.onCompactMediaBound);
    } else {
      this.compactMedia.removeListener(this.onCompactMediaBound);
    }
    this.compactMedia = undefined;
  }

  private setCompactLayout(matches: boolean): void {
    this.zone.run(() => {
      this.compactLayout = matches;
      if (matches) {
        this.endResize();
      }
    });
  }

  private attachScrollerWheel(): void {
    this.gridScrollerEl?.addEventListener('wheel', this.onScrollerWheelBound, {
      passive: false,
      capture: true
    });
  }

  private detachScrollerWheel(): void {
    this.gridScrollerEl?.removeEventListener('wheel', this.onScrollerWheelBound, true);
  }

  onScrollerWheel(event: WheelEvent): void {
    const scroller = this.gridScrollerEl;
    if (!scroller || event.deltaY === 0) {
      return;
    }

    const deltaY = this.normalizeWheelDelta(event, scroller);
    if (deltaY === 0) {
      return;
    }

    const maxScroll = Math.max(0, scroller.scrollHeight - scroller.clientHeight);
    const atTop = scroller.scrollTop <= 1;
    const atBottom = scroller.scrollTop >= maxScroll - 1;
    const scrollingUp = deltaY < 0;
    const scrollingDown = deltaY > 0;

    // Let the grid consume the wheel while it can still scroll.
    if ((scrollingUp && !atTop) || (scrollingDown && !atBottom)) {
      return;
    }

    const parent = this.findScrollableParent(scroller);
    if (!parent) {
      return;
    }

    const parentMax = Math.max(0, parent.scrollHeight - parent.clientHeight);
    const parentAtTop = parent.scrollTop <= 1;
    const parentAtBottom = parent.scrollTop >= parentMax - 1;
    if ((scrollingUp && parentAtTop) || (scrollingDown && parentAtBottom)) {
      return;
    }

    event.preventDefault();
    event.stopPropagation();
    parent.scrollTop += deltaY;
  }

  private normalizeWheelDelta(event: WheelEvent, scroller: HTMLElement): number {
    let delta = event.deltaY;
    if (event.deltaMode === WheelEvent.DOM_DELTA_LINE) {
      delta *= 16;
    } else if (event.deltaMode === WheelEvent.DOM_DELTA_PAGE) {
      delta *= scroller.clientHeight || 1;
    }
    return delta;
  }

  private findScrollableParent(from: HTMLElement): HTMLElement | null {
    // Prefer the app shell page scroller so nested list layouts chain correctly.
    const main = from.closest('.main-content') as HTMLElement | null;
    if (main) {
      return main;
    }

    let node: HTMLElement | null = from.parentElement;
    while (node) {
      const style = window.getComputedStyle(node);
      const overflowY = style.overflowY;
      const canScroll =
        (overflowY === 'auto' || overflowY === 'scroll' || overflowY === 'overlay') &&
        node.scrollHeight > node.clientHeight + 1;
      if (canScroll) {
        return node;
      }
      node = node.parentElement;
    }

    const scrollingElement = (document.scrollingElement || document.documentElement) as HTMLElement;
    if (scrollingElement.scrollHeight > scrollingElement.clientHeight + 1) {
      return scrollingElement;
    }
    return null;
  }

  private endResize(): void {
    this.resizeSession = null;
    this.resizing = false;
  }

  private syncColumnState(): void {
    const keys = new Set(this.columns.map((column) => column.key));
    [...this.hiddenKeys].forEach((key) => {
      if (!keys.has(key)) {
        this.hiddenKeys.delete(key);
      }
    });

    const nextWidths: Record<string, number> = {};
    this.columns.forEach((column) => {
      nextWidths[column.key] =
        this.columnWidths[column.key] != null
          ? this.columnWidths[column.key]
          : this.defaultColumnWidth(column);
    });
    this.columnWidths = nextWidths;
    this.rebuildVisibleColumns();
  }

  private rebuildVisibleColumns(): void {
    this.visibleColumns = this.columns.filter((column) => {
      if (this.hiddenKeys.has(column.key)) {
        return false;
      }
      // Hide dedicated Actions column when a row context menu is provided.
      if (this.hasContextMenu && column.key === 'actions') {
        return false;
      }
      return true;
    });
  }

  private parseWidthPx(width?: string): number | null {
    if (!width) {
      return null;
    }
    const rem = /^([\d.]+)rem$/i.exec(width.trim());
    if (rem) {
      return Math.round(Number(rem[1]) * 16);
    }
    const px = /^([\d.]+)px$/i.exec(width.trim());
    if (px) {
      return Math.round(Number(px[1]));
    }
    return null;
  }

  private rebuildTemplates(): void {
    this.templateMap.clear();
    this.cellTemplates?.forEach((item) => {
      if (item.columnKey) {
        this.templateMap.set(item.columnKey, item.template);
      }
    });
  }

  private pruneFilters(): void {
    const keys = new Set(this.columns.map((column) => column.key));
    const next: Record<string, string> = {};
    Object.entries(this.filters).forEach(([key, value]) => {
      if (keys.has(key)) {
        next[key] = value;
      }
    });
    this.filters = next;
  }

  private refreshView(): void {
    let next = [...(this.rows || [])];

    const activeFilters = Object.entries(this.filters).filter(([, value]) => !!value?.trim());
    if (activeFilters.length) {
      next = next.filter((row) =>
        activeFilters.every(([key, value]) => {
          const column = this.columns.find((item) => item.key === key);
          if (!column) {
            return true;
          }
          return matchesFilter(readCellValue(row, column), value, column.filterType || 'text');
        })
      );
    }

    if (this.sort.key && this.sort.direction) {
      const column = this.columns.find((item) => item.key === this.sort.key);
      if (column) {
        const direction = this.sort.direction;
        const kind = column.sortKind || 'text';
        next.sort((a, b) =>
          compareValues(readSortValue(a, column), readSortValue(b, column), direction, kind)
        );
      }
    }

    this.visibleRows = next;
    this.viewChange.emit({
      visible: this.visibleRows.length,
      loaded: (this.rows || []).length,
      filtered: this.hasActiveFilters()
    });
  }
}
