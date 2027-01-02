import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { ApplyButton } from '@features/applications/components/apply-button/apply-button';
import { Apply } from '@features/applications/services/apply';
import { CONTRACT_TYPES } from '@features/candidates/models/candidate.model';
import { Loader } from '@features/reputation/services/loader';
import { CompanyRatingLink, LoadArea } from '@features/reputation/ui';
import { EmptyState, PageHeader } from '@shared/ui';
import { CompanyLogo } from '../../components/company-logo/company-logo';
import { OfferFacts } from '../../components/offer-facts/offer-facts';
import { JobMatch, JobOffer, publishedText } from '../../models/job.model';
import { JobsApi } from '../../services/jobs.api';

/** /jobs, public: the open offers. A candidate also sees how many of the required skills they have. */
@Component({
  selector: 'app-job-list',
  imports: [
    FormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    ApplyButton,
    CompanyLogo,
    CompanyRatingLink,
    OfferFacts,
    PageHeader,
    EmptyState,
    LoadArea,
  ],
  templateUrl: './job-list.html',
  styleUrl: './job-list.scss',
})
export class JobList implements OnInit {
  private readonly api = inject(JobsApi);
  private readonly apply = inject(Apply);
  private readonly isCandidate = inject(AuthService).hasRole(Role.CANDIDAT);

  /** /jobs?q=...: the words typed in the search bar of the home page. */
  readonly q = input<string>();

  protected readonly publishedText = publishedText;
  protected readonly offers = new Loader<JobOffer[]>([]);
  protected readonly matches = signal<Record<string, JobMatch>>({});
  protected readonly search = signal('');
  protected readonly category = signal('');
  protected readonly contract = signal('');
  protected readonly contractTypes = CONTRACT_TYPES;

  /** Only the categories that have an offer. */
  protected readonly categories = computed(() =>
    [...new Set(this.offers.data().map((o) => o.categoryName))].sort((a, b) => a.localeCompare(b)),
  );

  protected readonly results = computed(() => {
    const words = this.search().toLowerCase().split(/\s+/).filter(Boolean);
    return this.offers.data().filter((o) => {
      if (this.category() && o.categoryName !== this.category()) return false;
      if (this.contract() && o.contractType !== this.contract()) return false;
      const skills = o.requiredSkills.map((s) => s.skillName);
      const text = [o.title, o.companyName, o.location, o.description, ...skills].join(' ').toLowerCase();
      return words.every((word) => text.includes(word));
    });
  });

  ngOnInit(): void {
    this.search.set(this.q() ?? '');
    this.load();
  }

  protected load(): void {
    this.offers.load(this.api.list());
    if (!this.isCandidate) return;
    this.apply.load();
    this.api
      .matches()
      .subscribe((list) => this.matches.set(Object.fromEntries(list.map((m) => [m.jobId, m]))));
  }

  protected clearFilters(): void {
    this.search.set('');
    this.category.set('');
    this.contract.set('');
  }
}
