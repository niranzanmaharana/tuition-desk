import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subject } from '../../../models/subject.model';
import { SubjectService } from '../../../services/subject.service';
import { ToastService } from '../../../services/toast.service';
import { EtDatePipe } from '../../../shared/date/et-date.pipe';

@Component({
  selector: 'app-subject-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, EtDatePipe],
  templateUrl: './subject-detail.component.html',
  styleUrl: './subject-detail.component.css'
})
export class SubjectDetailComponent implements OnInit {
  subject: Subject | null = null;
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private subjectService: SubjectService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.toast.error('Subject not found');
      return;
    }
    this.loadSubject(id);
  }

  private loadSubject(id: number): void {
    this.loading = true;
    this.subjectService.getSubjectById(id).subscribe({
      next: (subject) => {
        this.subject = subject;
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading subject:', error);
        this.toast.error('Could not load subject');
        this.loading = false;
      }
    });
  }
}
