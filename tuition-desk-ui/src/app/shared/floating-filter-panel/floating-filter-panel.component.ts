import { CommonModule } from '@angular/common';
import {
  Component,
  EventEmitter,
  HostListener,
  Input,
  Output
} from '@angular/core';

@Component({
  selector: 'app-floating-filter-panel',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './floating-filter-panel.component.html',
  styleUrl: './floating-filter-panel.component.css'
})
export class FloatingFilterPanelComponent {
  /** Shows a badge on the FAB when filters are currently applied. */
  @Input() active = false;
  @Input() title = 'Filters';

  @Output() apply = new EventEmitter<void>();
  @Output() clear = new EventEmitter<void>();
  @Output() openedChange = new EventEmitter<boolean>();

  open = false;

  toggle(): void {
    this.open = !this.open;
    this.openedChange.emit(this.open);
  }

  close(): void {
    if (!this.open) {
      return;
    }
    this.open = false;
    this.openedChange.emit(false);
  }

  onApply(): void {
    this.apply.emit();
    this.close();
  }

  onClear(): void {
    this.clear.emit();
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.close();
  }
}
