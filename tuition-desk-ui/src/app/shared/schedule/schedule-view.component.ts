import { Component, HostListener, Input, OnChanges, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  BatchScheduleValue,
  SCHEDULE_DAYS,
  SCHEDULE_TIME_FORMAT,
  displaySchedule,
  emptySchedule,
  parseSchedule
} from './schedule-format';

@Component({
  selector: 'app-schedule-view',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './schedule-view.component.html',
  styleUrl: './schedule-view.component.css'
})
export class ScheduleViewComponent implements OnChanges {
  @Input() schedule: string | null | undefined;
  @Input() title = 'Schedule';

  readonly days = SCHEDULE_DAYS;
  readonly timeFormat = SCHEDULE_TIME_FORMAT;

  open = false;
  parsed: BatchScheduleValue = emptySchedule();
  summary = '';
  hasSchedule = false;
  isStructured = false;

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['schedule']) {
      this.refresh();
      if (!this.hasSchedule) {
        this.open = false;
      }
    }
  }

  toggle(event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    if (!this.hasSchedule) {
      return;
    }
    this.open = !this.open;
  }

  close(): void {
    this.open = false;
  }

  isActive(dayKey: string): boolean {
    return this.parsed.days.includes(dayKey);
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.open) {
      this.close();
    }
  }

  private refresh(): void {
    this.summary = displaySchedule(this.schedule);
    this.hasSchedule = !!this.summary;
    this.parsed = parseSchedule(this.schedule);
    this.isStructured = this.parsed.days.length > 0 || !!this.parsed.startTime || !!this.parsed.endTime;
  }
}
