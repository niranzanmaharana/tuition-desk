import { Component, ElementRef, Input, OnDestroy, ViewChild, forwardRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ControlValueAccessor,
  FormControl,
  NG_VALUE_ACCESSOR,
  ReactiveFormsModule
} from '@angular/forms';
import { MatAutocompleteModule, MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import {
  Observable,
  Subject as RxSubject,
  catchError,
  debounceTime,
  distinctUntilChanged,
  map,
  of,
  startWith,
  switchMap,
  takeUntil
} from 'rxjs';
import { Subject } from '../../models/subject.model';
import { SubjectService } from '../../services/subject.service';
@Component({
  selector: 'app-subject-multi-select',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatAutocompleteModule],
  templateUrl: './subject-multi-select.component.html',
  styleUrl: './subject-multi-select.component.css',
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => SubjectMultiSelectComponent),
      multi: true
    }
  ]
})
export class SubjectMultiSelectComponent implements ControlValueAccessor, OnDestroy {
  @Input() placeholder = 'Type to search or add a subject';
  @ViewChild('subjectInput') subjectInput!: ElementRef<HTMLInputElement>;

  readonly inputControl = new FormControl('', { nonNullable: true });
  selected: Subject[] = [];
  filteredSubjects$!: Observable<Subject[]>;
  busy = false;
  private destroy$ = new RxSubject<void>();
  private onChange: (value: Subject[]) => void = () => {};
  private onTouched: () => void = () => {};

  constructor(private subjectService: SubjectService) {
    this.filteredSubjects$ = this.inputControl.valueChanges.pipe(
      startWith(''),
      debounceTime(200),
      distinctUntilChanged(),
      switchMap((value) => {
        const query = (value || '').trim();
        return this.subjectService.searchSubjects(query, true).pipe(
          map((subjects) =>
            subjects.filter((subject) => !this.selected.some((s) => s.id === subject.id))
          ),
          catchError(() => of([]))
        );
      }),
      takeUntil(this.destroy$)
    );
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  writeValue(value: Subject[] | null): void {
    this.selected = value ? [...value] : [];
  }

  registerOnChange(fn: (value: Subject[]) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    if (isDisabled) {
      this.inputControl.disable({ emitEvent: false });
    } else {
      this.inputControl.enable({ emitEvent: false });
    }
  }

  selectSuggestion(event: MatAutocompleteSelectedEvent): void {
    const subject = event.option.value as Subject;
    this.addSubject(subject);
    this.clearInput();
  }

  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter' || event.key === ',') {
      event.preventDefault();
      this.commitInput();
    } else if (event.key === 'Backspace' && !this.inputControl.value && this.selected.length) {
      this.removeSubject(this.selected[this.selected.length - 1]);
    }
  }

  commitInput(): void {
    const name = this.inputControl.value.trim();
    if (!name || this.inputControl.disabled || this.busy) {
      return;
    }
    if (this.selected.some((s) => s.name.toLowerCase() === name.toLowerCase())) {
      this.clearInput();
      return;
    }
    this.busy = true;
    this.subjectService.findOrCreate(name).subscribe({
      next: (subject) => {
        this.addSubject(subject);
        this.clearInput();
        this.busy = false;
      },
      error: (error) => {
        console.error('Error saving subject:', error);
        this.busy = false;
      }
    });
  }

  removeSubject(subject: Subject): void {
    if (this.inputControl.disabled) {
      return;
    }
    this.selected = this.selected.filter((s) => s.id !== subject.id);
    this.emitChange();
    this.onTouched();
    this.inputControl.updateValueAndValidity({ emitEvent: true });
  }

  markTouched(): void {
    this.onTouched();
  }

  displaySubject(subject: Subject | string | null): string {
    if (!subject || typeof subject === 'string') {
      return '';
    }
    return subject.name;
  }

  private addSubject(subject: Subject): void {
    if (!subject?.id || this.selected.some((s) => s.id === subject.id)) {
      return;
    }
    this.selected = [...this.selected, subject];
    this.emitChange();
    this.onTouched();
  }

  private clearInput(): void {
    this.inputControl.setValue('');
    if (this.subjectInput) {
      this.subjectInput.nativeElement.value = '';
    }
  }

  private emitChange(): void {
    this.onChange([...this.selected]);
  }
}
