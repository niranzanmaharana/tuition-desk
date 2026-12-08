import { CommonModule } from '@angular/common';
import { Component, HostBinding, Input, forwardRef } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

@Component({
  selector: 'app-password-input',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './password-input.component.html',
  styleUrl: './password-input.component.css',
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => PasswordInputComponent),
      multi: true
    }
  ]
})
export class PasswordInputComponent implements ControlValueAccessor {
  @Input() id = '';
  @Input() name = '';
  @Input() placeholder = '';
  @Input() autocomplete: string = 'current-password';
  /** `control` for form pages; `login` for the login field row. */
  @Input() variant: 'control' | 'login' = 'control';
  /** Start readonly and unlock on focus (login autofill decoy pattern). */
  @Input()
  set antifillUnlock(value: boolean) {
    this._antifillUnlock = !!value;
    if (this._antifillUnlock) {
      this.locked = true;
    }
  }
  get antifillUnlock(): boolean {
    return this._antifillUnlock;
  }

  @HostBinding('class.password-input-host--login')
  get hostLogin(): boolean {
    return this.variant === 'login';
  }

  visible = false;
  value = '';
  disabled = false;
  locked = false;
  private _antifillUnlock = false;

  private onChange: (value: string) => void = () => {};
  private onTouched: () => void = () => {};

  get inputType(): 'password' | 'text' {
    return this.visible ? 'text' : 'password';
  }

  get toggleLabel(): string {
    return this.visible ? 'Hide password' : 'Show password';
  }

  writeValue(value: string | null): void {
    this.value = value ?? '';
  }

  registerOnChange(fn: (value: string) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.disabled = isDisabled;
  }

  onInput(event: Event): void {
    const next = (event.target as HTMLInputElement | null)?.value ?? '';
    this.value = next;
    this.onChange(next);
  }

  onBlur(): void {
    this.onTouched();
  }

  onFocus(event: FocusEvent): void {
    if (!this.locked) {
      return;
    }
    const input = event.target as HTMLInputElement | null;
    input?.removeAttribute('readonly');
    this.locked = false;
  }

  toggleVisibility(event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    if (this.disabled) {
      return;
    }
    this.visible = !this.visible;
  }
}
