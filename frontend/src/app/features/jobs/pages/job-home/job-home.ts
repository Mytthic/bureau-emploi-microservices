import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Observable } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { JobsApi } from '../../services/jobs.api';
import {
  JobCategory,
  JobOfferHistory,
  JobOffer,
  JobOfferRequest,
  Recruiter,
} from '../../models/job.model';

@Component({
  selector: 'app-job-home',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    MatCardModule,
    MatIconModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './job-home.html',
  styleUrl: './job-home.scss',
})
export class JobHome implements OnInit {
  private readonly jobsApi = inject(JobsApi);
  private readonly fb = inject(FormBuilder);
  protected readonly auth = inject(AuthService);

  protected readonly isRecruiter = this.auth.hasRole(Role.RECRUTEUR);
  protected readonly isAdmin = this.auth.hasRole(Role.ADMIN);
  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly savingProfile = signal(false);
  protected readonly savingOffer = signal(false);
  protected readonly savingCategory = signal(false);
  protected readonly offers = signal<JobOffer[]>([]);
  protected readonly myOffers = signal<JobOffer[]>([]);
  protected readonly pendingOffers = signal<JobOffer[]>([]);
  protected readonly pendingRecruiters = signal<Recruiter[]>([]);
  protected readonly offerHistories = signal<Record<string, JobOfferHistory[]>>({});
  protected readonly historyOfferId = signal<string | null>(null);
  protected readonly categories = signal<JobCategory[]>([]);
  protected readonly recruiter = signal<Recruiter | null>(null);
  protected readonly recruiterMissing = signal(false);
  protected readonly recruiterLoadError = signal('');
  protected readonly dashboardError = signal('');
  protected readonly actionMessage = signal('');
  protected readonly editingOfferId = signal<string | null>(null);

  protected readonly searchForm = this.fb.nonNullable.group({
    title: '',
    location: '',
    categoryId: '',
  });

  protected readonly recruiterForm = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    companyName: ['', Validators.required],
    registrationNumber: ['', Validators.required],
    companySector: ['', Validators.required],
    address: ['', Validators.required],
  });

  protected readonly offerForm = this.fb.nonNullable.group({
    title: ['', Validators.required],
    description: ['', Validators.required],
    location: ['', Validators.required],
    contractType: ['', Validators.required],
    salaryMin: this.fb.control<number | null>(null, Validators.min(0)),
    salaryMax: this.fb.control<number | null>(null, Validators.min(0)),
    deadline: '',
    categoryId: ['', Validators.required],
    requiredSkills: '',
  });

  protected readonly categoryForm = this.fb.nonNullable.group({
    name: ['', Validators.required],
    description: ['', Validators.required],
  });

  ngOnInit(): void {
    this.loadCategories();
    this.loadOffers();
    if (this.isRecruiter) {
      this.loadRecruiter();
    }
    if (this.isAdmin) this.loadAdminQueues();
  }

  loadOffers(): void {
    const filters = this.searchForm.getRawValue();
    this.loading.set(true);
    this.failed.set(false);
    this.jobsApi.list(filters.title, filters.location, filters.categoryId).subscribe({
      next: (offers) => {
        this.offers.set(offers);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  loadCategories(): void {
    this.jobsApi.categories().subscribe({
      next: (categories) => this.categories.set(categories),
      error: () => this.dashboardError.set('Could not load job categories.'),
    });
  }

  loadRecruiter(): void {
    this.recruiterLoadError.set('');
    this.jobsApi.myRecruiterProfile().subscribe({
      next: (profile) => {
        this.recruiter.set(profile);
        this.recruiterMissing.set(false);
        this.recruiterForm.patchValue(profile);
        this.loadMyOffers();
      },
      error: (error: HttpErrorResponse) => {
        if (error.status === 404) {
          this.recruiterMissing.set(true);
          return;
        }
        this.recruiterLoadError.set(this.errorMessage(error, 'Could not load recruiter profile.'));
      },
    });
  }

  saveRecruiter(): void {
    if (this.recruiterForm.invalid) {
      this.recruiterForm.markAllAsTouched();
      return;
    }
    this.savingProfile.set(true);
    this.jobsApi.saveRecruiterProfile(this.recruiterForm.getRawValue()).subscribe({
      next: (profile) => {
        this.recruiter.set(profile);
        this.recruiterMissing.set(false);
        this.savingProfile.set(false);
        this.actionMessage.set('Recruiter profile saved.');
        this.loadMyOffers();
      },
      error: (error: HttpErrorResponse) => {
        this.savingProfile.set(false);
        this.dashboardError.set(this.errorMessage(error, 'Could not save recruiter profile.'));
      },
    });
  }

  loadMyOffers(): void {
    this.jobsApi.mine().subscribe({
      next: (offers) => this.myOffers.set(offers),
      error: (error: HttpErrorResponse) =>
        this.dashboardError.set(this.errorMessage(error, 'Could not load your offers.')),
    });
  }

  loadAdminQueues(): void {
    this.jobsApi.pendingOffers().subscribe({
      next: (offers) => this.pendingOffers.set(offers),
      error: (error: HttpErrorResponse) =>
        this.dashboardError.set(this.errorMessage(error, 'Could not load offers for review.')),
    });
    this.jobsApi.pendingRecruiters().subscribe({
      next: (recruiters) => this.pendingRecruiters.set(recruiters),
      error: (error: HttpErrorResponse) =>
        this.dashboardError.set(this.errorMessage(error, 'Could not load recruiters for review.')),
    });
  }

  saveOffer(): void {
    if (this.offerForm.invalid) {
      this.offerForm.markAllAsTouched();
      return;
    }
    const request = this.offerRequest();
    const offerId = this.editingOfferId();
    this.savingOffer.set(true);
    const request$ = offerId
      ? this.jobsApi.updateOffer(offerId, request)
      : this.jobsApi.createOffer(request);
    request$.subscribe({
      next: () => {
        this.savingOffer.set(false);
        this.editingOfferId.set(null);
        this.offerForm.reset(this.emptyOfferForm());
        this.actionMessage.set(offerId ? 'Job offer updated.' : 'Draft job offer created.');
        this.loadMyOffers();
      },
      error: (error: HttpErrorResponse) => {
        this.savingOffer.set(false);
        this.dashboardError.set(this.errorMessage(error, 'Could not save job offer.'));
      },
    });
  }

  editOffer(offer: JobOffer): void {
    this.editingOfferId.set(offer.id);
    this.offerForm.reset({
      title: offer.title,
      description: offer.description,
      location: offer.location,
      contractType: offer.contractType,
      salaryMin: offer.salaryMin,
      salaryMax: offer.salaryMax,
      deadline: offer.deadline ?? '',
      categoryId: offer.categoryId,
      requiredSkills: offer.requiredSkills.map((skill) => skill.skillName).join(', '),
    });
  }

  cancelEdit(): void {
    this.editingOfferId.set(null);
    this.offerForm.reset(this.emptyOfferForm());
  }

  submitOffer(offer: JobOffer): void {
    this.runAction(
      this.jobsApi.submitOffer(offer.id),
      'Offer submitted for administrator review.',
      () => this.loadMyOffers(),
    );
  }

  publishOffer(offer: JobOffer): void {
    this.runAction(this.jobsApi.publishOffer(offer.id), 'Offer published.', () => {
      this.loadMyOffers();
      this.loadOffers();
    });
  }

  closeOffer(offer: JobOffer): void {
    this.runAction(this.jobsApi.closeOffer(offer.id), 'Offer closed.', () => {
      this.loadMyOffers();
      this.loadOffers();
    });
  }

  deleteOffer(offer: JobOffer): void {
    if (!window.confirm(`Delete the ${offer.status.toLowerCase()} offer "${offer.title}"?`)) return;
    this.runAction(this.jobsApi.deleteOffer(offer.id), 'Job offer deleted.', () => {
      if (this.editingOfferId() === offer.id) this.cancelEdit();
      this.loadMyOffers();
    });
  }

  toggleHistory(offer: JobOffer): void {
    if (this.historyOfferId() === offer.id) {
      this.historyOfferId.set(null);
      return;
    }
    this.historyOfferId.set(offer.id);
    if (this.offerHistories()[offer.id]) return;
    this.jobsApi.history(offer.id).subscribe({
      next: (history) =>
        this.offerHistories.update((current) => ({ ...current, [offer.id]: history })),
      error: (error: HttpErrorResponse) =>
        this.dashboardError.set(this.errorMessage(error, 'Could not load offer history.')),
    });
  }

  approveOffer(offer: JobOffer): void {
    this.runAction(this.jobsApi.approveOffer(offer.id), 'Offer approved.', () => this.loadAdminQueues());
  }

  rejectOffer(offer: JobOffer): void {
    const reason = window.prompt('Reason for rejecting this job offer:');
    if (reason === null) return;
    this.runAction(
      this.jobsApi.rejectOffer(offer.id, reason.trim()),
      'Offer rejected.',
      () => this.loadAdminQueues(),
    );
  }

  verifyRecruiter(recruiter: Recruiter): void {
    this.runAction(
      this.jobsApi.verifyRecruiter(recruiter.id),
      'Recruiter verified.',
      () => this.loadAdminQueues(),
    );
  }

  rejectRecruiter(recruiter: Recruiter): void {
    this.runAction(
      this.jobsApi.rejectRecruiter(recruiter.id),
      'Recruiter rejected.',
      () => this.loadAdminQueues(),
    );
  }

  saveCategory(): void {
    if (this.categoryForm.invalid) {
      this.categoryForm.markAllAsTouched();
      return;
    }
    this.savingCategory.set(true);
    this.jobsApi.createCategory(this.categoryForm.getRawValue()).subscribe({
      next: () => {
        this.savingCategory.set(false);
        this.categoryForm.reset({ name: '', description: '' });
        this.actionMessage.set('Job category added.');
        this.loadCategories();
      },
      error: (error: HttpErrorResponse) => {
        this.savingCategory.set(false);
        this.dashboardError.set(this.errorMessage(error, 'Could not create job category.'));
      },
    });
  }

  private offerRequest(): JobOfferRequest {
    const form = this.offerForm.getRawValue();
    const requiredSkills = form.requiredSkills
      .split(',')
      .map((skill) => skill.trim())
      .filter(Boolean)
      .map((skill) => ({
        skillCode: skill.toUpperCase().replace(/[^A-Z0-9]+/g, '_'),
        skillName: skill,
        requiredLevel: 1,
        mandatory: true,
      }));
    return {
      title: form.title.trim(),
      description: form.description.trim(),
      location: form.location.trim(),
      contractType: form.contractType.trim(),
      salaryMin: form.salaryMin,
      salaryMax: form.salaryMax,
      deadline: form.deadline || null,
      categoryId: form.categoryId,
      requiredSkills,
    };
  }

  private emptyOfferForm() {
    return {
      title: '',
      description: '',
      location: '',
      contractType: '',
      salaryMin: null,
      salaryMax: null,
      deadline: '',
      categoryId: '',
      requiredSkills: '',
    };
  }

  private runAction(
    request: Observable<unknown>,
    successMessage: string,
    refresh: () => void,
  ): void {
    this.dashboardError.set('');
    this.actionMessage.set('');
    request.subscribe({
      next: () => {
        this.actionMessage.set(successMessage);
        refresh();
      },
      error: (error: HttpErrorResponse) =>
        this.dashboardError.set(this.errorMessage(error, 'The requested action failed.')),
    });
  }

  private errorMessage(error: HttpErrorResponse, fallback: string): string {
    const message = error.error?.error;
    return typeof message === 'string' ? message : fallback;
  }
}
