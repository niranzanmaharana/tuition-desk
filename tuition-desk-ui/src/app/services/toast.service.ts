import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import {
  ToastComponent,
  ToastData,
  ToastKind
} from '../shared/toast/toast.component';

@Injectable({ providedIn: 'root' })
export class ToastService {
  private readonly snackBar = inject(MatSnackBar);

  success(message: string, duration = 4000): void {
    this.show('success', 'Success', message, duration);
  }

  error(message: string, duration = 6000): void {
    this.show('error', 'Error', message, duration);
  }

  info(message: string, duration = 4000): void {
    this.show('info', 'Info', message, duration);
  }

  warning(message: string, duration = 5000): void {
    this.show('warning', 'Warning', message, duration);
  }

  private show(kind: ToastKind, title: string, message: string, duration: number): void {
    const text = (message || '').trim();
    if (!text) {
      return;
    }

    const data: ToastData = { kind, title, message: text, duration };

    this.snackBar.openFromComponent(ToastComponent, {
      data,
      duration,
      horizontalPosition: 'end',
      verticalPosition: 'bottom',
      panelClass: ['et-toast-panel']
    });
  }
}
