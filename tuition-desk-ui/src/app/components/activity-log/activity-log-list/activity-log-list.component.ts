import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { ActivityLogService } from '../../../services/activity-log.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { ActivityLog, ActivityLogScope } from '../../../models/activity-log.model';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';
import { PageSizeSelectComponent } from '../../../shared/page-size-select/page-size-select.component';

interface ActivityDayGroup {
  key: string;
  label: string;
  items: ActivityLog[];
}

@Component({
  selector: 'app-activity-log-list',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FloatingFilterPanelComponent, PageSizeSelectComponent],
  templateUrl: './activity-log-list.component.html',
  styleUrl: './activity-log-list.component.css'
})
export class ActivityLogListComponent implements OnInit {
  logs: ActivityLog[] = [];
  dayGroups: ActivityDayGroup[] = [];
  filterForm: FormGroup;
  loading = false;
  loadingMore = false;
  page = 0;
  pageSize = LIST_PAGE_SIZE;
  hasMore = false;
  totalElements = 0;
  isAdmin = false;

  readonly maxLookbackDays = 7;

  constructor(
    private activityLogService: ActivityLogService,
    private auth: AuthService,
    private fb: FormBuilder,
    private toast: ToastService
  ) {
    this.isAdmin = this.auth.hasFeature(this.auth.features.FEATURE_ACTIVITY_ORG);
    this.filterForm = this.fb.group({
      scope: ['MINE' as ActivityLogScope],
      entityName: ['']
    });
  }

  ngOnInit(): void {
    this.reload();
  }

  get showActor(): boolean {
    return this.isAdmin && this.filterForm.get('scope')?.value === 'ORG';
  }

  hasActiveListFilters(): boolean {
    const raw = this.filterForm.getRawValue();
    return !!(String(raw.entityName || '').trim() || raw.scope !== 'MINE');
  }

  applyFilters(): void {
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.patchValue({
      scope: 'MINE',
      entityName: ''
    });
    this.reload();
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
    this.hasMore = false;
    this.loadPage(false);
  }

  loadMore(): void {
    if (this.loading || this.loadingMore || !this.hasMore) {
      return;
    }
    this.loadPage(true);
  }

  actorName(log: ActivityLog): string {
    if (!this.showActor) {
      return 'You';
    }
    return (log.actorUsername || '').trim() || 'Someone';
  }

  actorInitials(log: ActivityLog): string {
    const name = this.actorName(log);
    if (name === 'You') {
      return 'YO';
    }
    const parts = name.split(/[\s._-]+/).filter(Boolean);
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return name.slice(0, 2).toUpperCase();
  }

  actionVerb(log: ActivityLog): string {
    switch ((log.action || '').toUpperCase()) {
      case 'CREATE':
        return 'created';
      case 'DELETE':
        return 'deleted';
      case 'UPDATE':
        return 'updated';
      default:
        return (log.action || 'changed').toLowerCase();
    }
  }

  actionIcon(log: ActivityLog): string {
    switch ((log.action || '').toUpperCase()) {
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

  entityLabel(log: ActivityLog): string {
    const entity = this.humanizeEntity(log.entityName || 'Record');
    const id = (log.entityId || '').trim();
    return id ? `${entity} (${id})` : entity;
  }

  fieldLabel(log: ActivityLog): string {
    return this.humanizeField(log.fieldName || '');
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
      minute: '2-digit'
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

    const raw = this.filterForm.getRawValue();
    let scope: ActivityLogScope = raw.scope === 'ORG' ? 'ORG' : 'MINE';
    if (!this.isAdmin) {
      scope = 'MINE';
    }

    this.activityLogService
      .search({
        scope,
        entityName: raw.entityName || null,
        page: this.page,
        size: this.pageSize
      })
      .subscribe({
        next: (response) => {
          this.logs = append ? [...this.logs, ...response.content] : response.content;
          this.dayGroups = this.groupByDay(this.logs);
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

  private groupByDay(logs: ActivityLog[]): ActivityDayGroup[] {
    const groups = new Map<string, ActivityDayGroup>();
    const today = this.startOfDay(new Date());
    const yesterday = new Date(today);
    yesterday.setDate(yesterday.getDate() - 1);

    for (const log of logs) {
      const date = log.createdAt ? new Date(log.createdAt) : null;
      const valid = date && !Number.isNaN(date.getTime()) ? date : null;
      const day = valid ? this.startOfDay(valid) : null;
      const key = day ? day.toISOString().slice(0, 10) : 'unknown';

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

      const existing = groups.get(key);
      if (existing) {
        existing.items.push(log);
      } else {
        groups.set(key, { key, label, items: [log] });
      }
    }

    return [...groups.values()];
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
