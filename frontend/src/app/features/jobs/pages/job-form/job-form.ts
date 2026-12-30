import { Component, ElementRef, OnInit, computed, inject, input, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { CONTRACT_TYPES } from '@features/candidates/models/candidate.model';
import { CandidatesApi } from '@features/candidates/services/candidates.api';
import { Loader } from '@features/reputation/services/loader';
import { LoadArea } from '@features/reputation/ui';
import { NotificationService } from '@shared/services/notification.service';
import { PageHeader } from '@shared/ui';
import { JobCategory, JobOffer, JobOfferRequest } from '../../models/job.model';
import { JobsApi } from '../../services/jobs.api';

const SALARY = [Validators.min(0), Validators.max(100_000)];

/** Refuses a text made only of spaces, like @NotBlank in Java. */
const notBlank = (control: AbstractControl): ValidationErrors | null =>
  String(control.value ?? '').trim() ? null : { required: true };

/** /jobs/new and /jobs/:id/edit, RECRUTEUR. The rules are the same as in JobOfferRequest.java. */
@Component({
  selector: 'app-job-form',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatAutocompleteModule,
    MatButtonModule,
    MatCardModule,
    MatChipsModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    PageHeader,
    LoadArea,
  ],
  templateUrl: './job-form.html',
  styles: `
    .form-grid {
      row-gap: 8px;
    }
    .salary-error {
      margin: 0 0 8px;
      color: var(--mat-sys-error);
      font: var(--mat-sys-body-small);
    }
  `,
})
export class JobForm implements OnInit {
  private readonly api = inject(JobsApi);
  private readonly candidates = inject(CandidatesApi);
  private readonly notify = inject(NotificationService);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  /** Route parameter ":id": undefined for a new offer. */
  readonly id = input<string>();

  protected readonly page = new Loader<{ categories: JobCategory[]; offer?: JobOffer }>({ categories: [] });
  protected readonly contractTypes = CONTRACT_TYPES;
  protected readonly today = new Date().toLocaleDateString('sv'); // local date, like 2026-12-29
  protected readonly saving = signal(false);

  protected readonly form = this.fb.group(
    {
      title: ['', [notBlank, Validators.maxLength(150)]],
      location: ['', [notBlank, Validators.maxLength(100)]],
      contractType: ['', Validators.required],
      categoryId: ['', Validators.required],
      salaryMin: new FormControl<number | null>(null, SALARY),
      salaryMax: new FormControl<number | null>(null, SALARY),
      deadline: ['', (c: AbstractControl) => (c.value && c.value < this.today ? { past: true } : null)],
      description: ['', [notBlank, Validators.maxLength(5000)]],
    },
    {
      validators: ({ value }) =>
        value.salaryMin !== null && value.salaryMax !== null && value.salaryMin > value.salaryMax
          ? { salary: true }
          : null,
    },
  );

  protected readonly maxSkills = 20;
  protected readonly skills = signal<string[]>([]);
  /** The text being typed in the skills field. */
  protected readonly skill = this.fb.control('', Validators.maxLength(100));
  private readonly skillField = viewChild<ElementRef<HTMLInputElement>>('skillField');
  private readonly typedSkill = toSignal(this.skill.valueChanges, { initialValue: '' });
  private readonly knownSkills = signal<string[]>([]);
  protected readonly suggestions = computed(() => {
    const typed = this.typedSkill().trim().toLowerCase();
    if (!typed) return [];
    const starts = (name: string) => Number(name.toLowerCase().startsWith(typed));
    return this.knownSkills()
      .filter((name) => name.toLowerCase().includes(typed) && !this.hasSkill(name))
      .sort((a, b) => starts(b) - starts(a))
      .slice(0, 8);
  });

  ngOnInit(): void {
    this.load();
    // Only suggestions: without them the recruiter can still type
    this.candidates
      .listKnownSkills()
      .subscribe({ next: (list) => this.knownSkills.set(list.map((s) => s.name)), error: () => {} });
  }

  protected load(): void {
    const id = this.id();
    const offer = id ? this.api.mine().pipe(map((list) => list.find((o) => o.id === id))) : of(undefined);
    this.page.load(forkJoin({ categories: this.api.categories(), offer }), ({ offer }) => {
      if (offer) this.fill(offer);
      else if (id) this.router.navigateByUrl('/jobs/mine'); // not an offer of this recruiter
    });
  }

  private fill(offer: JobOffer): void {
    // A contract written before the list existed is not in it: the recruiter chooses again
    const known = CONTRACT_TYPES.some((type) => type.value === offer.contractType);
    this.form.patchValue({
      ...offer,
      deadline: offer.deadline ?? '',
      contractType: known ? offer.contractType : '',
    });
    this.skills.set(offer.requiredSkills.map((s) => s.skillName));
  }

  private hasSkill(name: string): boolean {
    return this.skills().some((s) => s.toLowerCase() === name.toLowerCase());
  }

  protected addSkill(text: string): void {
    const typed = text.trim();
    if (typed.length > 100) return; // the text stays in the field, in red
    if (typed && !this.hasSkill(typed) && this.skills().length < this.maxSkills) {
      // "java" typed by hand becomes "Java", the known name
      const known = this.knownSkills().find((s) => s.toLowerCase() === typed.toLowerCase());
      this.skills.update((list) => [...list, known ?? typed]);
    }
    this.skill.setValue('');
    // In a chip grid, the autocomplete does not empty the text field itself
    const field = this.skillField()?.nativeElement;
    if (field) field.value = '';
  }

  protected removeSkill(name: string): void {
    this.skills.update((list) => list.filter((s) => s !== name));
  }

  protected save(thenSubmit: boolean): void {
    this.addSkill(this.skill.value); // a skill was typed, but Enter was forgotten
    if (this.form.invalid || this.skill.invalid) {
      this.form.markAllAsTouched(); // shows the messages under the wrong fields
      this.form.markAllAsDirty();
      return;
    }
    const id = this.id();
    const request = this.request();
    this.saving.set(true);
    (id ? this.api.updateOffer(id, request) : this.api.createOffer(request))
      .pipe(
        // If only the second step fails, the draft is saved: it can be submitted from "My job offers"
        switchMap((saved) =>
          thenSubmit ? this.api.submitOffer(saved.id).pipe(catchError(() => of(saved))) : of(saved),
        ),
      )
      .subscribe({
        next: (saved) => {
          if (saved.status === 'PENDING') this.notify.success('Sent to the administrator');
          else if (!thenSubmit) this.notify.success('Draft saved');
          this.router.navigateByUrl('/jobs/mine');
        },
        error: () => this.saving.set(false),
      });
  }

  private request(): JobOfferRequest {
    const value = this.form.getRawValue();
    return {
      ...value,
      title: value.title.trim(),
      location: value.location.trim(),
      description: value.description.trim(),
      deadline: value.deadline || null,
      requiredSkills: this.skills().map((name) => ({
        skillCode: name.toUpperCase(),
        skillName: name,
        requiredLevel: 1,
        mandatory: true,
      })),
    };
  }
}
