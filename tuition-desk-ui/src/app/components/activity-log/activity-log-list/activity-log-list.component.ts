import { Component, ElementRef, HostListener, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { ActivityLogService } from '../../../services/activity-log.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { ActivityActor, ActivityLog, ActivityLogScope } from '../../../models/activity-log.model';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { toApiDate } from '../../../shared/date/date-format';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';
import { PageSizeSelectComponent } from '../../../shared/page-size-select/page-size-select.component';

/** Unique identifiers shown under CREATE summaries on the list. */
const CREATE_UNIQUE_FIELDS = new Set([
  'receiptNumber',
  'referenceNumber',
  'username',
  'code',
  'rollNumber',
  'registrationNumber',
  'staffCode'
]);

interface ActivityDetailLine {
  text: string;
  oldValue?: string | null;
  newValue?: string | null;
  kind: 'create' | 'update' | 'plain';
  /** Log rows to open when this line is selected. */
  logs: ActivityLog[];
}

interface ActivityEntityBlock {
  key: string;
  entityName: string;
  entityId?: string | null;
  action: string;
  headline: string;
  details: ActivityDetailLine[];
  logs: ActivityLog[];
}

interface ActivitySessionGroup {
  sessionId: string;
  createdAt: string;
  actorUsername?: string | null;
  createdBy?: number | null;
  primaryAction: string;
  entities: ActivityEntityBlock[];
  changeCount: number;
  expanded: boolean;
}

interface ActivityDayGroup {
  key: string;
  label: string;
  sessions: ActivitySessionGroup[];
}

interface SelectedChange {
  title: string;
  action: string;
  entityName: string;
  entityId?: string | null;
  actorUsername?: string | null;
  createdBy?: number | null;
  createdAt: string;
  sessionId?: string | null;
  logs: ActivityLog[];
}

@Component({
  selector: 'app-activity-log-list',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    DateInputComponent,
    FloatingFilterPanelComponent,
    PageSizeSelectComponent
  ],
  templateUrl: './activity-log-list.component.html',
  styleUrl: './activity-log-list.component.css'
})
export class ActivityLogListComponent implements OnInit, OnDestroy {
  logs: ActivityLog[] = [];
  dayGroups: ActivityDayGroup[] = [];
  filterForm: FormGroup;
  loading = false;
  loadingMore = false;
  page = 0;
  pageSize = LIST_PAGE_SIZE;
  hasMore = false;
  totalElements = 0;
  sessionCount = 0;
  isAdmin = false;
  actors: ActivityActor[] = [];
  selectedChange: SelectedChange | null = null;

  /** Keep the dialog above the app shell sidebar by mounting on document.body. */
  @ViewChild('detailOverlay')
  set detailOverlay(ref: ElementRef<HTMLElement> | undefined) {
    const el = ref?.nativeElement;
    if (!el || typeof document === 'undefined') {
      return;
    }
    if (el.parentElement !== document.body) {
      document.body.appendChild(el);
    }
  }

  readonly maxLookbackDays = 7;
  readonly minFilterDate: Date;
  readonly maxFilterDate: Date;
  private readonly defaultStartDate: string;
  private readonly defaultEndDate: string;
  /** Criteria currently driving the list — only updated by Apply / Clear. */
  private appliedFilters: {
    scope: ActivityLogScope;
    userId: string;
    entityName: string;
    startDate: string;
    endDate: string;
  };

  constructor(
    private activityLogService: ActivityLogService,
    private auth: AuthService,
    private fb: FormBuilder,
    private toast: ToastService
  ) {
    this.isAdmin = this.auth.hasFeature(this.auth.features.FEATURE_ACTIVITY_ORG);
    const today = this.startOfDay(new Date());
    const earliest = new Date(today);
    earliest.setDate(earliest.getDate() - (this.maxLookbackDays - 1));
    this.minFilterDate = earliest;
    this.maxFilterDate = today;
    this.defaultStartDate = toApiDate(earliest)!;
    this.defaultEndDate = toApiDate(today)!;
    this.appliedFilters = this.defaultFilterValues();
    this.filterForm = this.fb.group({
      scope: [this.appliedFilters.scope],
      userId: [this.appliedFilters.userId],
      entityName: [this.appliedFilters.entityName],
      startDate: [this.appliedFilters.startDate],
      endDate: [this.appliedFilters.endDate]
    });
  }

  ngOnInit(): void {
    if (this.isAdmin) {
      this.loadActors();
    }
    this.reload();
  }

  ngOnDestroy(): void {
    this.selectedChange = null;
  }

  get showActor(): boolean {
    return this.isAdmin && this.filterForm.get('scope')?.value === 'ORG';
  }

  get showUserFilter(): boolean {
    return this.isAdmin && this.filterForm.get('scope')?.value === 'ORG';
  }

  hasActiveListFilters(): boolean {
    const raw = this.appliedFilters;
    return !!(
      String(raw.entityName || '').trim() ||
      raw.scope !== 'MINE' ||
      String(raw.userId || '').trim() ||
      raw.startDate !== this.defaultStartDate ||
      raw.endDate !== this.defaultEndDate
    );
  }

  onFilterPanelOpened(_open: boolean): void {
    // Opening resets the draft; closing without Apply discards uncommitted edits.
    this.syncFormFromApplied();
  }

  onScopeChange(): void {
    if (this.filterForm.get('scope')?.value !== 'ORG') {
      this.filterForm.patchValue({ userId: '' }, { emitEvent: false });
    }
  }

  applyFilters(): void {
    const raw = this.filterForm.getRawValue();
    const start = String(raw.startDate || '').trim();
    const end = String(raw.endDate || '').trim();
    if (start && end && end < start) {
      this.toast.error('End date must be on or after start date');
      return;
    }
    this.appliedFilters = {
      scope: raw.scope === 'ORG' ? 'ORG' : 'MINE',
      userId: String(raw.userId || '').trim(),
      entityName: String(raw.entityName || '').trim(),
      startDate: start || this.defaultStartDate,
      endDate: end || this.defaultEndDate
    };
    if (this.appliedFilters.scope !== 'ORG') {
      this.appliedFilters.userId = '';
    }
    this.syncFormFromApplied();
    this.reload();
  }

  clearFilters(): void {
    this.appliedFilters = this.defaultFilterValues();
    this.syncFormFromApplied();
    this.reload();
  }

  actorOptionLabel(actor: ActivityActor): string {
    const name = (actor.fullName || '').trim();
    const username = (actor.username || '').trim();
    if (name && username && name !== username) {
      return `${name} (${username})`;
    }
    return name || username || `User #${actor.id}`;
  }

  onPageSizeChange(size: number): void {
    if (size === this.pageSize) {
      return;
    }
    this.pageSize = size;
    this.reload();
  }

  reload(): void {
    this.page = 0;
    this.logs = [];
    this.dayGroups = [];
    this.sessionCount = 0;
    this.hasMore = false;
    this.selectedChange = null;
    this.loadPage(false);
  }

  loadMore(): void {
    if (this.loading || this.loadingMore || !this.hasMore) {
      return;
    }
    this.loadPage(true);
  }

  toggleSession(session: ActivitySessionGroup, event?: Event): void {
    event?.stopPropagation();
    session.expanded = !session.expanded;
  }

  openEntityChange(session: ActivitySessionGroup, block: ActivityEntityBlock, event?: Event): void {
    event?.stopPropagation();
    // UPDATE: only open when a single field changed; otherwise pick a field line
    if (block.action === 'UPDATE') {
      if (block.logs.length !== 1) {
        return;
      }
      const log = block.logs[0];
      this.selectedChange = {
        title: `${this.entityLabel(block.entityName)} · ${this.fieldLabel(log.fieldName)}`,
        action: block.action,
        entityName: block.entityName,
        entityId: block.entityId,
        actorUsername: log.actorUsername || session.actorUsername,
        createdBy: log.createdBy ?? session.createdBy,
        createdAt: log.createdAt || session.createdAt,
        sessionId: session.sessionId,
        logs: [log]
      };
      return;
    }
    // CREATE/DELETE: open that record only (not the whole session group)
    this.selectedChange = {
      title: block.headline,
      action: block.action,
      entityName: block.entityName,
      entityId: block.entityId,
      actorUsername: session.actorUsername,
      createdBy: session.createdBy,
      createdAt: block.logs[0]?.createdAt || session.createdAt,
      sessionId: session.sessionId,
      logs: block.logs
    };
  }

  openLineChange(
    session: ActivitySessionGroup,
    block: ActivityEntityBlock,
    line: ActivityDetailLine,
    event?: Event
  ): void {
    event?.stopPropagation();
    // UPDATE lines: open that particular field change
    if (block.action === 'UPDATE' && line.logs.length) {
      const log = line.logs[0];
      this.selectedChange = {
        title: `${this.entityLabel(block.entityName)} · ${line.text}`,
        action: block.action,
        entityName: block.entityName,
        entityId: block.entityId,
        actorUsername: log.actorUsername || session.actorUsername,
        createdBy: log.createdBy ?? session.createdBy,
        createdAt: log.createdAt || session.createdAt,
        sessionId: session.sessionId,
        logs: line.logs
      };
      return;
    }
    // CREATE nested unique lines still open the full created record
    this.openEntityChange(session, block, event);
  }

  closeChange(): void {
    this.selectedChange = null;
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.selectedChange) {
      this.closeChange();
    }
  }

  actorName(session: Pick<ActivitySessionGroup, 'actorUsername'> | SelectedChange): string {
    if (!this.showActor) {
      return 'You';
    }
    return (session.actorUsername || '').trim() || 'Someone';
  }

  actionVerb(action: string): string {
    switch ((action || '').toUpperCase()) {
      case 'CREATE':
        return 'added';
      case 'DELETE':
        return 'deleted';
      case 'UPDATE':
        return 'updated';
      default:
        return (action || 'changed').toLowerCase();
    }
  }

  actionIcon(action: string): string {
    switch ((action || '').toUpperCase()) {
      case 'CREATE':
        return 'fa-plus';
      case 'DELETE':
        return 'fa-trash';
      case 'UPDATE':
        return 'fa-pen';
      default:
        return 'fa-clock-rotate-left';
    }
  }

  sessionSummary(session: ActivitySessionGroup): string {
    if (session.entities.length === 1) {
      return session.entities[0].headline;
    }
    const verbs = new Set(session.entities.map((e) => this.actionVerb(e.action)));
    if (verbs.size === 1) {
      return `${[...verbs][0]} ${session.entities.length} records`;
    }
    return `performed ${session.entities.length} activities`;
  }

  fieldLabel(name: string | null | undefined): string {
    return this.humanizeField(name || '') || '—';
  }

  entityLabel(name: string | null | undefined): string {
    return this.humanizeEntity(name || 'Record');
  }

  formatTime(value: string | null | undefined): string {
    if (!value) {
      return '';
    }
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return value;
    }
    return date.toLocaleTimeString(undefined, {
      hour: 'numeric',
      minute: '2-digit'
    });
  }

  formatDateTime(value: string | null | undefined): string {
    if (!value) {
      return '—';
    }
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return value;
    }
    return date.toLocaleString(undefined, {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: 'numeric',
      minute: '2-digit',
      second: '2-digit'
    });
  }

  displayValue(value: string | null | undefined): string {
    const text = (value ?? '').trim();
    return text || '—';
  }

  private loadPage(append: boolean): void {
    if (append) {
      this.loadingMore = true;
    } else {
      this.loading = true;
    }

    const raw = this.appliedFilters;
    let scope: ActivityLogScope = raw.scope === 'ORG' ? 'ORG' : 'MINE';
    if (!this.isAdmin) {
      scope = 'MINE';
    }

    const from = this.toStartDateTime(raw.startDate);
    const to = this.toEndDateTime(raw.endDate);
    const userIdRaw = String(raw.userId || '').trim();
    const userId = scope === 'ORG' && userIdRaw ? Number(userIdRaw) : null;

    this.activityLogService
      .search({
        scope,
        entityName: raw.entityName || null,
        userId: userId != null && !Number.isNaN(userId) ? userId : null,
        from,
        to,
        page: this.page,
        size: this.pageSize
      })
      .subscribe({
        next: (response) => {
          this.logs = append ? [...this.logs, ...response.content] : response.content;
          this.dayGroups = this.groupByDayAndSession(this.logs);
          this.sessionCount = this.dayGroups.reduce((sum, day) => sum + day.sessions.length, 0);
          this.hasMore = response.hasNext;
          this.totalElements = response.totalElements;
          this.page = response.page + 1;
          this.loading = false;
          this.loadingMore = false;
        },
        error: (error) => {
          console.error('Error loading activity logs:', error);
          this.toast.error(error.error?.message || error.error || 'Could not load activity logs');
          this.loading = false;
          this.loadingMore = false;
        }
      });
  }

  private defaultFilterValues(): {
    scope: ActivityLogScope;
    userId: string;
    entityName: string;
    startDate: string;
    endDate: string;
  } {
    return {
      scope: 'MINE',
      userId: '',
      entityName: '',
      startDate: this.defaultStartDate,
      endDate: this.defaultEndDate
    };
  }

  private syncFormFromApplied(): void {
    this.filterForm.patchValue({ ...this.appliedFilters }, { emitEvent: false });
  }

  private loadActors(): void {
    this.activityLogService.listActors().subscribe({
      next: (actors) => {
        this.actors = actors || [];
      },
      error: (error) => {
        console.error('Error loading activity actors:', error);
        this.actors = [];
      }
    });
  }

  private toStartDateTime(dateStr: string | null | undefined): string | null {
    const api = toApiDate(dateStr);
    return api ? `${api}T00:00:00` : null;
  }

  private toEndDateTime(dateStr: string | null | undefined): string | null {
    const api = toApiDate(dateStr);
    return api ? `${api}T23:59:59` : null;
  }

  private groupByDayAndSession(logs: ActivityLog[]): ActivityDayGroup[] {
    const dayOrder: string[] = [];
    const days = new Map<string, { key: string; label: string; sessionOrder: string[]; sessions: Map<string, ActivityLog[]> }>();
    const today = this.startOfDay(new Date());
    const yesterday = new Date(today);
    yesterday.setDate(yesterday.getDate() - 1);

    for (const log of logs) {
      const date = log.createdAt ? new Date(log.createdAt) : null;
      const valid = date && !Number.isNaN(date.getTime()) ? date : null;
      const day = valid ? this.startOfDay(valid) : null;
      const dayKey = day ? day.toISOString().slice(0, 10) : 'unknown';

      let label = 'Unknown date';
      if (day) {
        if (day.getTime() === today.getTime()) {
          label = 'Today';
        } else if (day.getTime() === yesterday.getTime()) {
          label = 'Yesterday';
        } else {
          label = day.toLocaleDateString(undefined, {
            day: 'numeric',
            month: 'long',
            year: 'numeric'
          });
        }
      }

      let dayBucket = days.get(dayKey);
      if (!dayBucket) {
        dayBucket = { key: dayKey, label, sessionOrder: [], sessions: new Map() };
        days.set(dayKey, dayBucket);
        dayOrder.push(dayKey);
      }

      const sessionKey = (log.sessionId || '').trim() || `solo-${log.id}`;
      let sessionLogs = dayBucket.sessions.get(sessionKey);
      if (!sessionLogs) {
        sessionLogs = [];
        dayBucket.sessions.set(sessionKey, sessionLogs);
        dayBucket.sessionOrder.push(sessionKey);
      }
      sessionLogs.push(log);
    }

    return dayOrder.map((dayKey) => {
      const dayBucket = days.get(dayKey)!;
      const sessions = dayBucket.sessionOrder.map((sessionKey) =>
        this.toSessionGroup(sessionKey, dayBucket.sessions.get(sessionKey)!)
      );
      return { key: dayBucket.key, label: dayBucket.label, sessions };
    });
  }

  private toSessionGroup(sessionId: string, logs: ActivityLog[]): ActivitySessionGroup {
    const entityOrder: string[] = [];
    const entityMap = new Map<string, { entityName: string; entityId?: string | null; action: string; changes: ActivityLog[] }>();

    for (const log of logs) {
      const action = (log.action || 'UPDATE').toUpperCase();
      const key = `${log.entityName || 'Record'}|${log.entityId || ''}|${action}`;
      let bucket = entityMap.get(key);
      if (!bucket) {
        bucket = {
          entityName: log.entityName || 'Record',
          entityId: log.entityId,
          action,
          changes: []
        };
        entityMap.set(key, bucket);
        entityOrder.push(key);
      }
      bucket.changes.push(log);
    }

    const entities: ActivityEntityBlock[] = entityOrder.map((key) => {
      const bucket = entityMap.get(key)!;
      return {
        key,
        entityName: bucket.entityName,
        entityId: bucket.entityId,
        action: bucket.action,
        headline: this.entityHeadline(bucket.entityName, bucket.entityId, bucket.action),
        details: this.buildSummaryDetails(bucket.action, bucket.changes),
        logs: bucket.changes
      };
    });

    const primaryAction = entities[0]?.action || 'UPDATE';
    const first = logs[0];

    return {
      sessionId,
      createdAt: first?.createdAt || '',
      actorUsername: first?.actorUsername,
      createdBy: first?.createdBy,
      primaryAction,
      entities,
      changeCount: logs.length,
      expanded: true
    };
  }

  private entityHeadline(entityName: string, entityId: string | null | undefined, action: string): string {
    const entity = this.humanizeEntity(entityName || 'Record');
    const id = (entityId || '').trim();
    const idPart = id ? ` with id: ${id}` : '';
    switch ((action || '').toUpperCase()) {
      case 'CREATE':
        return `${entity} added${idPart}`;
      case 'DELETE':
        return `${entity} deleted${idPart}`;
      case 'UPDATE':
        return `${entity} updated${idPart}`;
      default:
        return `${entity} changed${idPart}`;
    }
  }

  private buildSummaryDetails(action: string, changes: ActivityLog[]): ActivityDetailLine[] {
    const upper = (action || '').toUpperCase();
    if (upper === 'CREATE') {
      return changes
        .filter((log) => this.isCreateVisibleField(log.fieldName))
        .map((log) => ({
          kind: 'create' as const,
          text: this.createDetailText(log),
          newValue: log.newValue,
          logs: [log]
        }));
    }
    if (upper === 'UPDATE') {
      return changes
        .filter((log) => !!(log.fieldName || '').trim())
        .map((log) => ({
          kind: 'update' as const,
          text: this.humanizeField(log.fieldName || ''),
          oldValue: log.oldValue,
          newValue: log.newValue,
          logs: [log]
        }));
    }
    return [];
  }

  private createDetailText(log: ActivityLog): string {
    const field = (log.fieldName || '').trim();
    const label = this.humanizeField(field);
    const value = this.displayValue(log.newValue);
    if (CREATE_UNIQUE_FIELDS.has(field)) {
      return `${label} generated with value: ${value}`;
    }
    return `${label}: ${value}`;
  }

  private isCreateVisibleField(fieldName: string | null | undefined): boolean {
    const field = (fieldName || '').trim();
    if (!field) {
      return false;
    }
    if (CREATE_UNIQUE_FIELDS.has(field)) {
      return true;
    }
    return field.endsWith('Id') && field !== 'tenantId';
  }

  private startOfDay(date: Date): Date {
    return new Date(date.getFullYear(), date.getMonth(), date.getDate());
  }

  private humanizeEntity(name: string): string {
    const cleaned = name.replace(/([a-z])([A-Z])/g, '$1 $2').trim();
    return cleaned || 'Record';
  }

  private humanizeField(name: string): string {
    if (!name) {
      return '';
    }
    const cleaned = name
      .replace(/_/g, ' ')
      .replace(/([a-z])([A-Z])/g, '$1 $2')
      .trim();
    return cleaned.replace(/\b\w/g, (ch) => ch.toUpperCase());
  }
}
