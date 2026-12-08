import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import {
  MAT_SNACK_BAR_DATA,
  MatSnackBarRef
} from '@angular/material/snack-bar';

export type ToastKind = 'success' | 'error' | 'info' | 'warning';

export interface ToastData {
  kind: ToastKind;
  title: string;
  message: string;
  duration: number;
}

@Component({
  selector: 'app-toast',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './toast.component.html',
  styleUrl: './toast.component.css'
})
export class ToastComponent implements OnInit {
  readonly data = inject<ToastData>(MAT_SNACK_BAR_DATA);
  private readonly ref = inject(MatSnackBarRef<ToastComponent>);

  progressActive = false;

  get iconClass(): string {
    switch (this.data.kind) {
      case 'success':
        return 'fa-check';
      case 'warning':
        return 'fa-exclamation';
      case 'error':
        return 'fa-exclamation';
      default:
        return 'fa-info';
    }
  }

  ngOnInit(): void {
    // Start progress after paint so the CSS transition runs.
    requestAnimationFrame(() => {
      this.progressActive = true;
    });
  }

  dismiss(): void {
    this.ref.dismiss();
  }
}
