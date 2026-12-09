import { CommonModule } from '@angular/common';
import { Component, Input, OnChanges, SimpleChanges } from '@angular/core';
import { resolveAssetUrl } from '../../core/api-base';

@Component({
  selector: 'app-student-avatar',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './student-avatar.component.html',
  styleUrl: './student-avatar.component.css'
})
export class StudentAvatarComponent implements OnChanges {
  @Input() photoUrl: string | null | undefined;
  @Input() name = '';
  /** sm | md | lg */
  @Input() size: 'sm' | 'md' | 'lg' = 'md';

  imageFailed = false;

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['photoUrl']) {
      this.imageFailed = false;
    }
  }

  get resolvedUrl(): string | null {
    if (this.imageFailed) {
      return null;
    }
    return resolveAssetUrl(this.photoUrl);
  }

  get initials(): string {
    if (!this.name?.trim()) {
      return '?';
    }
    const parts = this.name.trim().split(/\s+/).filter(Boolean).slice(0, 2);
    return parts.map((p) => p.charAt(0).toUpperCase()).join('');
  }

  onImageError(): void {
    this.imageFailed = true;
  }
}
