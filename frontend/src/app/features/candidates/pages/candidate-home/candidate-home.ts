import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { MatTabsModule } from '@angular/material/tabs';
import { forkJoin } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import {
  CONTRACT_TYPES,
  CandidateResponse,
  CandidateSkillResponse,
  CompletionResponse,
  ContractType,
  CvResponse,
  DiplomaResponse,
  ExperienceResponse,
  JobPreferenceResponse,
  SKILL_LEVELS,
  SkillLevel,
  SkillResponse,
} from '../../models/candidate.model';
import { CandidatesApi } from '../../services/candidates.api';
import { CandidateDirectory } from '../candidate-directory/candidate-directory';

@Component({
  selector: 'app-candidate-home',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatCheckboxModule,
    MatChipsModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
    MatSelectModule,
    MatTableModule,
    MatTabsModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
    CandidateDirectory,
  ],
  templateUrl: './candidate-home.html',
  styleUrl: './candidate-home.scss',
})
export class CandidateHome implements OnInit {
  private readonly candidatesApi = inject(CandidatesApi);
  private readonly auth = inject(AuthService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  private readonly fb = inject(FormBuilder);

  protected readonly isCandidate = computed(() => this.auth.hasRole(Role.CANDIDAT));
  protected readonly canConsult = computed(() =>
    this.auth.hasAnyRole([Role.RECRUTEUR, Role.AGENT_MEDIATION, Role.ADMIN]),
  );

  protected readonly skillLevels = SKILL_LEVELS;
  protected readonly contractTypes = CONTRACT_TYPES;

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly savingProfile = signal(false);
  protected readonly uploadingCv = signal(false);
  protected readonly savingDiploma = signal(false);
  protected readonly savingExperience = signal(false);
  protected readonly savingSkill = signal(false);
  protected readonly savingPreferences = signal(false);

  protected readonly selectedTabIndex = signal(0);

  protected readonly profile = signal<CandidateResponse | null>(null);
  protected readonly completion = signal<CompletionResponse | null>(null);
  protected readonly cvs = signal<CvResponse[]>([]);
  protected readonly diplomas = signal<DiplomaResponse[]>([]);
  protected readonly experiences = signal<ExperienceResponse[]>([]);
  protected readonly mySkills = signal<CandidateSkillResponse[]>([]);
  protected readonly skillCatalogue = signal<SkillResponse[]>([]);
  protected readonly preferences = signal<JobPreferenceResponse | null>(null);

  protected readonly editingDiplomaId = signal<string | null>(null);
  protected readonly editingExperienceId = signal<string | null>(null);
  protected readonly editingSkillId = signal<string | null>(null);

  protected readonly availableSkills = computed(() => {
    const declaredIds = new Set(this.mySkills().map((cs) => cs.skill.id));
    return this.skillCatalogue().filter((s) => !declaredIds.has(s.id));
  });

  protected readonly cvColumns = ['fileName', 'uploadedAt', 'primary', 'actions'];

  protected readonly profileForm = this.fb.nonNullable.group({
    firstName: ['', [Validators.required, Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.maxLength(100)]],
    phone: ['', [Validators.maxLength(30)]],
    city: ['', [Validators.maxLength(100)]],
    educationLevel: ['', [Validators.maxLength(100)]],
  });

  protected readonly diplomaForm = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(200)]],
    institution: ['', [Validators.required, Validators.maxLength(200)]],
    specialty: ['', [Validators.maxLength(200)]],
    graduationYear: [
      new Date().getFullYear(),
      [Validators.required, Validators.min(1950), Validators.max(2100)],
    ],
  });

  protected readonly experienceForm = this.fb.nonNullable.group({
    position: ['', [Validators.required, Validators.maxLength(200)]],
    company: ['', [Validators.required, Validators.maxLength(200)]],
    startDate: ['', [Validators.required]],
    endDate: [''],
    description: ['', [Validators.maxLength(2000)]],
  });

  protected readonly skillForm = this.fb.nonNullable.group({
    skillId: ['', [Validators.required]],
    level: ['INTERMEDIATE' as SkillLevel, [Validators.required]],
    yearsExperience: [null as number | null, [Validators.min(0), Validators.max(60)]],
  });

  protected readonly preferencesForm = this.fb.nonNullable.group({
    desiredPosition: ['', [Validators.required, Validators.maxLength(200)]],
    preferredCity: ['', [Validators.maxLength(100)]],
    contractType: ['CDI' as ContractType, [Validators.required]],
    remoteAccepted: [false],
  });

  ngOnInit(): void {
    if (this.isCandidate()) {
      this.loadCandidateDossier();
    }
  }

  loadCandidateDossier(): void {
    this.loading.set(true);
    this.failed.set(false);

    this.candidatesApi.getMyProfileOptional().subscribe({
      next: (profile) => {
        this.profile.set(profile);
        if (!profile) {
          this.prefillProfileFromAuth();
          this.loading.set(false);
          return;
        }
        this.patchProfileForm(profile);
        this.loadDossierSections();
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  private loadDossierSections(): void {
    forkJoin({
      completion: this.candidatesApi.getCompletion(),
      cvs: this.candidatesApi.listCvs(),
      diplomas: this.candidatesApi.listDiplomas(),
      experiences: this.candidatesApi.listExperiences(),
      mySkills: this.candidatesApi.listMySkills(),
      catalogue: this.candidatesApi.listSkillCatalogue(),
      preferences: this.candidatesApi.getMyPreferencesOptional(),
    }).subscribe({
      next: (res) => {
        this.completion.set(res.completion);
        this.cvs.set(res.cvs);
        this.diplomas.set(res.diplomas);
        this.experiences.set(res.experiences);
        this.mySkills.set(res.mySkills);
        this.skillCatalogue.set(res.catalogue);
        this.preferences.set(res.preferences);
        if (res.preferences) {
          this.preferencesForm.patchValue({
            desiredPosition: res.preferences.desiredPosition,
            preferredCity: res.preferences.preferredCity ?? '',
            contractType: res.preferences.contractType,
            remoteAccepted: res.preferences.remoteAccepted,
          });
        }
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  private refreshCompletionAndProfile(): void {
    forkJoin({
      profile: this.candidatesApi.getMyProfileOptional(),
      completion: this.candidatesApi.getCompletion(),
    }).subscribe({
      next: ({ profile, completion }) => {
        if (profile) this.profile.set(profile);
        this.completion.set(completion);
      },
    });
  }

  private prefillProfileFromAuth(): void {
    const parts = this.auth.fullName().trim().split(/\s+/).filter(Boolean);
    this.profileForm.patchValue({
      firstName: parts[0] ?? '',
      lastName: parts.slice(1).join(' '),
    });
  }

  private patchProfileForm(p: CandidateResponse): void {
    this.profileForm.patchValue({
      firstName: p.firstName,
      lastName: p.lastName,
      phone: p.phone ?? '',
      city: p.city ?? '',
      educationLevel: p.educationLevel ?? '',
    });
  }

  saveProfile(): void {
    if (this.profileForm.invalid || this.savingProfile()) return;
    const raw = this.profileForm.getRawValue();
    const firstName = raw.firstName.trim();
    const lastName = raw.lastName.trim();
    if (!firstName || !lastName) {
      this.notify.error('First name and last name are required.');
      return;
    }

    const payload = {
      firstName,
      lastName,
      phone: raw.phone.trim() || null,
      city: raw.city.trim() || null,
      educationLevel: raw.educationLevel.trim() || null,
    };

    this.savingProfile.set(true);
    const isCreate = !this.profile();
    const call$ = isCreate
      ? this.candidatesApi.createProfile(payload)
      : this.candidatesApi.updateProfile(payload);

    call$.subscribe({
      next: (saved) => {
        this.profile.set(saved);
        this.patchProfileForm(saved);
        this.savingProfile.set(false);
        this.notify.success(isCreate ? 'Profile created' : 'Profile updated');
        if (isCreate) {
          this.loadDossierSections();
        } else {
          this.refreshCompletionAndProfile();
        }
      },
      error: () => {
        this.savingProfile.set(false);
      },
    });
  }

  // ----- CVs -----

  onCvSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;

    const ext = file.name.split('.').pop()?.toLowerCase() ?? '';
    if (!['pdf', 'doc', 'docx'].includes(ext)) {
      this.notify.error('Only PDF, DOC, or DOCX files are allowed.');
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      this.notify.error('File exceeds the 5 MB limit.');
      return;
    }

    this.uploadingCv.set(true);
    this.candidatesApi.uploadCv(file).subscribe({
      next: () => {
        this.uploadingCv.set(false);
        this.notify.success(`CV "${file.name}" uploaded`);
        this.reloadCvs();
        this.refreshCompletionAndProfile();
      },
      error: () => {
        this.uploadingCv.set(false);
      },
    });
  }

  setPrimaryCv(cv: CvResponse): void {
    if (cv.isPrimary) return;
    this.candidatesApi.setPrimaryCv(cv.id).subscribe({
      next: () => {
        this.notify.success(`"${cv.fileName}" is now your primary CV`);
        this.reloadCvs();
      },
    });
  }

  downloadCv(cv: CvResponse): void {
    this.candidatesApi.downloadCv(cv.id).subscribe({
      next: (response) => {
        const blob = response.body;
        if (!blob) return;
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = cv.fileName;
        link.click();
        URL.revokeObjectURL(url);
      },
    });
  }

  deleteCv(cv: CvResponse): void {
    this.confirm
      .ask({
        title: 'Delete CV?',
        message: `Remove "${cv.fileName}" from your dossier?`,
        confirmText: 'Delete',
        danger: true,
      })
      .subscribe((confirmed) => {
        if (!confirmed) return;
        this.candidatesApi.deleteCv(cv.id).subscribe({
          next: () => {
            this.notify.success('CV deleted');
            this.reloadCvs();
            this.refreshCompletionAndProfile();
          },
        });
      });
  }

  private reloadCvs(): void {
    this.candidatesApi.listCvs().subscribe({
      next: (list) => this.cvs.set(list),
    });
  }

  // ----- Diplomas -----

  editDiploma(d: DiplomaResponse): void {
    this.editingDiplomaId.set(d.id);
    this.diplomaForm.patchValue({
      title: d.title,
      institution: d.institution,
      specialty: d.specialty ?? '',
      graduationYear: d.graduationYear,
    });
  }

  cancelDiplomaEdit(): void {
    this.editingDiplomaId.set(null);
    this.diplomaForm.reset({
      title: '',
      institution: '',
      specialty: '',
      graduationYear: new Date().getFullYear(),
    });
  }

  saveDiploma(): void {
    if (this.diplomaForm.invalid || this.savingDiploma()) return;
    const raw = this.diplomaForm.getRawValue();
    const payload = {
      title: raw.title.trim(),
      institution: raw.institution.trim(),
      specialty: raw.specialty.trim() || null,
      graduationYear: Number(raw.graduationYear),
    };

    const editingId = this.editingDiplomaId();
    this.savingDiploma.set(true);
    const call$ = editingId
      ? this.candidatesApi.updateDiploma(editingId, payload)
      : this.candidatesApi.addDiploma(payload);

    call$.subscribe({
      next: () => {
        this.savingDiploma.set(false);
        this.notify.success(editingId ? 'Diploma updated' : 'Diploma added');
        this.cancelDiplomaEdit();
        this.reloadDiplomas();
        this.refreshCompletionAndProfile();
      },
      error: () => {
        this.savingDiploma.set(false);
      },
    });
  }

  deleteDiploma(d: DiplomaResponse): void {
    this.confirm
      .ask({
        title: 'Delete diploma?',
        message: `Remove "${d.title}" (${d.institution})?`,
        confirmText: 'Delete',
        danger: true,
      })
      .subscribe((confirmed) => {
        if (!confirmed) return;
        this.candidatesApi.deleteDiploma(d.id).subscribe({
          next: () => {
            this.notify.success('Diploma deleted');
            if (this.editingDiplomaId() === d.id) this.cancelDiplomaEdit();
            this.reloadDiplomas();
            this.refreshCompletionAndProfile();
          },
        });
      });
  }

  private reloadDiplomas(): void {
    this.candidatesApi.listDiplomas().subscribe({
      next: (list) => this.diplomas.set(list),
    });
  }

  // ----- Experiences -----

  editExperience(e: ExperienceResponse): void {
    this.editingExperienceId.set(e.id);
    this.experienceForm.patchValue({
      position: e.position,
      company: e.company,
      startDate: e.startDate,
      endDate: e.endDate ?? '',
      description: e.description ?? '',
    });
  }

  cancelExperienceEdit(): void {
    this.editingExperienceId.set(null);
    this.experienceForm.reset({
      position: '',
      company: '',
      startDate: '',
      endDate: '',
      description: '',
    });
  }

  saveExperience(): void {
    if (this.experienceForm.invalid || this.savingExperience()) return;
    const raw = this.experienceForm.getRawValue();
    if (raw.endDate && raw.endDate < raw.startDate) {
      this.notify.error('End date must be on or after the start date.');
      return;
    }

    const payload = {
      position: raw.position.trim(),
      company: raw.company.trim(),
      startDate: raw.startDate,
      endDate: raw.endDate || null,
      description: raw.description.trim() || null,
    };

    const editingId = this.editingExperienceId();
    this.savingExperience.set(true);
    const call$ = editingId
      ? this.candidatesApi.updateExperience(editingId, payload)
      : this.candidatesApi.addExperience(payload);

    call$.subscribe({
      next: () => {
        this.savingExperience.set(false);
        this.notify.success(editingId ? 'Experience updated' : 'Experience added');
        this.cancelExperienceEdit();
        this.reloadExperiences();
        this.refreshCompletionAndProfile();
      },
      error: () => {
        this.savingExperience.set(false);
      },
    });
  }

  deleteExperience(e: ExperienceResponse): void {
    this.confirm
      .ask({
        title: 'Delete experience?',
        message: `Remove "${e.position}" at ${e.company}?`,
        confirmText: 'Delete',
        danger: true,
      })
      .subscribe((confirmed) => {
        if (!confirmed) return;
        this.candidatesApi.deleteExperience(e.id).subscribe({
          next: () => {
            this.notify.success('Experience deleted');
            if (this.editingExperienceId() === e.id) this.cancelExperienceEdit();
            this.reloadExperiences();
            this.refreshCompletionAndProfile();
          },
        });
      });
  }

  private reloadExperiences(): void {
    this.candidatesApi.listExperiences().subscribe({
      next: (list) => this.experiences.set(list),
    });
  }

  // ----- Skills -----

  editCandidateSkill(cs: CandidateSkillResponse): void {
    this.editingSkillId.set(cs.skill.id);
    this.skillForm.controls.skillId.disable();
    this.skillForm.patchValue({
      skillId: cs.skill.id,
      level: cs.level,
      yearsExperience: cs.yearsExperience,
    });
  }

  cancelSkillEdit(): void {
    this.editingSkillId.set(null);
    this.skillForm.controls.skillId.enable();
    this.skillForm.reset({
      skillId: '',
      level: 'INTERMEDIATE',
      yearsExperience: null,
    });
  }

  saveCandidateSkill(): void {
    if (this.skillForm.invalid || this.savingSkill()) return;
    const raw = this.skillForm.getRawValue();
    const editingId = this.editingSkillId();
    const years =
      raw.yearsExperience === null || raw.yearsExperience === undefined || raw.yearsExperience === ('' as unknown)
        ? null
        : Number(raw.yearsExperience);

    this.savingSkill.set(true);
    const call$ = editingId
      ? this.candidatesApi.updateMySkill(editingId, { level: raw.level, yearsExperience: years })
      : this.candidatesApi.addMySkill({
          skillId: raw.skillId,
          level: raw.level,
          yearsExperience: years,
        });

    call$.subscribe({
      next: () => {
        this.savingSkill.set(false);
        this.notify.success(editingId ? 'Skill updated' : 'Skill added');
        this.cancelSkillEdit();
        this.reloadMySkills();
        this.refreshCompletionAndProfile();
      },
      error: () => {
        this.savingSkill.set(false);
      },
    });
  }

  removeCandidateSkill(cs: CandidateSkillResponse): void {
    this.confirm
      .ask({
        title: 'Remove skill?',
        message: `Remove "${cs.skill.name}" from your profile?`,
        confirmText: 'Remove',
        danger: true,
      })
      .subscribe((confirmed) => {
        if (!confirmed) return;
        this.candidatesApi.removeMySkill(cs.skill.id).subscribe({
          next: () => {
            this.notify.success('Skill removed');
            if (this.editingSkillId() === cs.skill.id) this.cancelSkillEdit();
            this.reloadMySkills();
            this.refreshCompletionAndProfile();
          },
        });
      });
  }

  private reloadMySkills(): void {
    this.candidatesApi.listMySkills().subscribe({
      next: (list) => this.mySkills.set(list),
    });
  }

  // ----- Job Preferences -----

  savePreferences(): void {
    if (this.preferencesForm.invalid || this.savingPreferences()) return;
    const raw = this.preferencesForm.getRawValue();
    this.savingPreferences.set(true);
    this.candidatesApi
      .savePreferences({
        desiredPosition: raw.desiredPosition.trim(),
        preferredCity: raw.preferredCity.trim() || null,
        contractType: raw.contractType,
        remoteAccepted: raw.remoteAccepted,
      })
      .subscribe({
        next: (saved) => {
          this.preferences.set(saved);
          this.savingPreferences.set(false);
          this.notify.success('Job preferences saved');
          this.refreshCompletionAndProfile();
        },
        error: () => {
          this.savingPreferences.set(false);
        },
      });
  }

  // ----- Navigation helper from completion missing chips -----

  jumpToMissingSection(missingItem: string): void {
    const label = missingItem.toLowerCase();
    if (label.includes('cv')) {
      this.selectedTabIndex.set(1);
    } else if (label.includes('dipl')) {
      this.selectedTabIndex.set(2);
    } else if (label.includes('exp')) {
      this.selectedTabIndex.set(3);
    } else if (label.includes('comp')) {
      this.selectedTabIndex.set(4);
    } else if (label.includes('préf') || label.includes('pref')) {
      this.selectedTabIndex.set(5);
    } else {
      this.selectedTabIndex.set(0);
    }
  }
}
