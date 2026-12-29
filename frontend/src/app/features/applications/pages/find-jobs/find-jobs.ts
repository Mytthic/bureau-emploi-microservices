import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader } from '@shared/ui';
import { JobOffer, isOpen, jobCompany, jobLocation } from '../../models/job-offer.model';
import { JobOffersApi } from '../../services/job-offers.api';
import { ApplicationsApi } from '../../services/applications.api';
import {
  ApplicationFormData,
  ApplicationFormDialog,
  ApplicationFormResult,
} from '../../components/application-form-dialog/application-form-dialog';

/**
 * CANDIDAT: /applications/jobs
 * The job offers published in MS2 job-service, with a search box, and an "Apply" button on each one.
 * MS2 is not written yet: the list stays empty until it is (nothing to change here then).
 */
@Component({
  selector: 'app-find-jobs',
  imports: [
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    PageHeader,
    EmptyState,
    LoadingState,
  ],
  templateUrl: './find-jobs.html',
  styleUrl: './find-jobs.scss',
})
export class FindJobs implements OnInit {
  private readonly jobsApi = inject(JobOffersApi);
  private readonly api = inject(ApplicationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly router = inject(Router);

  protected readonly loading = signal(false);
  /** null = MS2 job-service does not answer (not written / not started yet). */
  protected readonly jobs = signal<JobOffer[] | null>([]);
  protected readonly search = signal('');

  protected readonly jobCompany = jobCompany;
  protected readonly jobLocation = jobLocation;

  /** Open offers matching the search (title, company, place, contract). */
  protected readonly results = computed(() => {
    const words = this.search().toLowerCase().split(/\s+/).filter(Boolean);
    return (this.jobs() ?? [])
      .filter(isOpen)
      .filter((job) => {
        const text = [job.title, jobCompany(job), jobLocation(job), job.contractType, job.description]
          .join(' ')
          .toLowerCase();
        return words.every((w) => text.includes(w));
      });
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.jobsApi.list().subscribe((jobs) => {
      this.jobs.set(jobs);
      this.loading.set(false);
    });
  }

  onSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
  }

  /** job = chosen in the list; missing = the candidate types the id of the offer. */
  apply(job?: JobOffer): void {
    this.dialog
      .open<ApplicationFormDialog, ApplicationFormData, ApplicationFormResult>(ApplicationFormDialog, {
        data: { job },
        width: '560px',
      })
      .afterClosed()
      .subscribe((result) => {
        if (!result?.cv || !result.jobOfferId) return;
        this.api.applyWithCv(result.jobOfferId, result.cv, result.coverLetter).subscribe(() => {
          this.notify.success('Application sent');
          this.router.navigateByUrl('/applications/mine');
        });
      });
  }
}
