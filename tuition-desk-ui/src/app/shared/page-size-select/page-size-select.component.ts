import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { LIST_PAGE_SIZE, LIST_PAGE_SIZE_OPTIONS, ListPageSize } from '../../models/page.model';

@Component({
  selector: 'app-page-size-select',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './page-size-select.component.html',
  styleUrl: './page-size-select.component.css'
})
export class PageSizeSelectComponent {
  @Input() id = 'pageSize';
  @Input() label = 'Per load';
  @Input() value: number = LIST_PAGE_SIZE;
  @Output() valueChange = new EventEmitter<number>();

  readonly options: readonly ListPageSize[] = LIST_PAGE_SIZE_OPTIONS;

  onModelChange(raw: number | string): void {
    const next = typeof raw === 'number' ? raw : Number(raw);
    if (!Number.isFinite(next) || next === this.value) {
      return;
    }
    this.valueChange.emit(next);
  }
}
