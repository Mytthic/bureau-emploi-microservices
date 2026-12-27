import { Component, OnInit, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { Application, candidateLabel } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';

const UUID_PATTERN = /^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$/;
/** Remembers the last job offer opened by the recruiter in this browser. */
const LAST_JOB_KEY = 'ms3.lastJobOfferId';

/**
 * RECRUTEUR (and ADMIN): /applications/job?jobId=...
 * The applications received for one job offer.
 * Until MS2 has a page "My job offers", the recruiter types the job offer id.
 */
@Component({
  selector: 'app-job-applications',
  imports: [
    DatePipe,
    RouterLink,
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatTableModule,
    MatTooltipModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './job-applications.html',
  styleUrl: './job-applications.scss',
})
export class JobApplications implements OnInit {
  /** From the URL query parameter ?jobId=... */
  readonly jobId = input<string>();

  private readonly api = inject(ApplicationsApi);
  private readonly router = inject(Router);

  protected readonly jobOfferId = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(UUID_PATTERN)],
  });
  /**
   * The <form> MUST be bound to a FormGroup: Angular then handles (ngSubmit) itself.
   * Without it, the browser does a classic form submit and RELOADS the page (the field becomes empty).
   */
  protected readonly searchForm = new FormGroup({ jobOfferId: this.jobOfferId });

  /** The job offer whose applications are shown (null = nothing searched yet). */
  protected readonly shownJob = signal<string | null>(null);
  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly applications = signal<Application[]>([]);

  protected readonly columns = ['candidate', 'status', 'appliedAt', 'actions'];
  protected readonly candidateLabel = candidateLabel;

  ngOnInit(): void {
    const start = this.jobId() || readLastJob();
    if (start) {
      this.jobOfferId.setValue(start);
      this.load(start);
    }
  }

  search(): void {
    if (this.jobOfferId.invalid) return;
    const id = this.jobOfferId.value.trim();
    // put the id in the URL, so "Back" from a detail page comes here again
    this.router.navigate([], { queryParams: { jobId: id } });
    this.load(id);
  }

  load(id: string): void {
    this.shownJob.set(id);
    saveLastJob(id);
    this.loading.set(true);
    this.failed.set(false);
    this.api.byJobOffer(id).subscribe({
      next: (list) => {
        this.applications.set(list);
        this.loading.set(false);
      },
      // 403 = this offer is not yours (message shown by the interceptor)
      error: () => {
        this.applications.set([]);
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }
}

// Browser storage can be missing or blocked: never let it break the page.
function readLastJob(): string | null {
  try {
    return localStorage.getItem(LAST_JOB_KEY);
  } catch {
    return null;
  }
}

function saveLastJob(id: string): void {
  try {
    localStorage.setItem(LAST_JOB_KEY, id);
  } catch {
    /* ignore */
  }
}
