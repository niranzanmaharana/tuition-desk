import { NgIf } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { resolveAssetUrl } from '../../../core/api-base';
import { AuthService } from '../../../services/auth.service';
import { OrgService } from '../../../services/org.service';

@Component({
  selector: 'app-institute-settings',
  standalone: true,
  imports: [NgIf, ReactiveFormsModule],
  templateUrl: './institute-settings.component.html',
  styleUrl: './institute-settings.component.css'
})
export class InstituteSettingsComponent implements OnInit {
  private readonly org = inject(OrgService);
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  loading = true;
  saving = false;
  uploading = false;
  error = '';
  success = '';
  code = '';
  hasLogo = false;
  previewUrl: string | null = null;

  form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(255)]],
    address: ['', Validators.maxLength(500)],
    city: ['', Validators.maxLength(120)],
    email: ['', [Validators.email, Validators.maxLength(180)]],
    contactNumber: ['', Validators.maxLength(40)],
    website: ['', Validators.maxLength(255)]
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.org.getSettings().subscribe({
      next: settings => {
        this.form.reset({
          name: settings.name || '',
          address: settings.address || '',
          city: settings.city || '',
          email: settings.email || '',
          contactNumber: settings.contactNumber || '',
          website: settings.website || ''
        });
        this.code = settings.code;
        this.hasLogo = settings.hasLogo;
        this.previewUrl = resolveAssetUrl(settings.logoUrl);
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.error = err?.error?.message || 'Could not load institute settings';
      }
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving = true;
    this.error = '';
    this.success = '';
    const value = this.form.getRawValue();
    this.org.updateSettings({
      name: value.name.trim(),
      address: value.address.trim(),
      city: value.city.trim(),
      email: value.email.trim(),
      contactNumber: value.contactNumber.trim(),
      website: value.website.trim()
    }).subscribe({
      next: session => {
        this.auth.applySession(session);
        this.saving = false;
        this.success = 'Institute details saved';
      },
      error: err => {
        this.saving = false;
        this.error = err?.error?.message || 'Could not save institute details';
      }
    });
  }

  onLogoSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) {
      return;
    }
    this.uploading = true;
    this.error = '';
    this.success = '';
    this.org.uploadLogo(file).subscribe({
      next: session => {
        this.auth.applySession(session);
        this.hasLogo = !!session.hasLogo;
        this.previewUrl = resolveAssetUrl(session.logoUrl);
        this.uploading = false;
        this.success = 'Logo updated';
      },
      error: err => {
        this.uploading = false;
        this.error = err?.error?.message || 'Could not upload logo';
      }
    });
  }

  removeLogo(): void {
    if (!this.hasLogo || this.uploading) {
      return;
    }
    this.uploading = true;
    this.error = '';
    this.success = '';
    this.org.clearLogo().subscribe({
      next: session => {
        this.auth.applySession(session);
        this.hasLogo = false;
        this.previewUrl = null;
        this.uploading = false;
        this.success = 'Logo removed';
      },
      error: err => {
        this.uploading = false;
        this.error = err?.error?.message || 'Could not remove logo';
      }
    });
  }
}
