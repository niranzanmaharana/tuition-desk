import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Alphanumeric (letters, digits, hyphens) ending with a number, e.g. G10MATH01 / EVE-12 */
export const ENTITY_CODE_PATTERN = /^[A-Za-z0-9-]*\d+$/;

export function entityCodeValidator(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const raw = control.value;
    if (raw == null || String(raw).trim() === '') {
      return null;
    }
    return ENTITY_CODE_PATTERN.test(String(raw).trim()) ? null : { entityCode: true };
  };
}
