import { NgTemplateOutlet } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { ROLE_LABELS, Role } from '@core/auth/roles';
import { initials } from '@features/jobs/components/company-logo/company-logo';
import { Loader } from '@features/reputation/services/loader';
import { FormDialogService, LoadArea } from '@features/reputation/ui';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { StatusBadge } from '@shared/ui';
import { AccountUpdate, UserAccount } from '../../user.model';
import { UsersApi } from '../../users.api';
import { WorkProfile, WorkProfiles } from './work-profile';

/** The icon of each information. */
const ICONS: Record<string, string> = {
  phone: 'call',
  city: 'place',
  educationLevel: 'school',
  companyName: 'apartment',
  registrationNumber: 'tag',
  companySector: 'category',
  address: 'place',
  specialty: 'star',
  qualification: 'workspace_premium',
};

/**
 * "My profile", the same page for the 5 roles:
 * 1. the account (name, email), 2. the profile of the role (see work-profile.ts),
 * 3. the password and the deactivation.
 */
@Component({
  selector: 'app-profile',
  imports: [
    NgTemplateOutlet,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    StatusBadge,
    LoadArea,
  ],
  templateUrl: './profile.html',
  styleUrl: './profile.scss',
})
export class Profile implements OnInit {
  private readonly api = inject(UsersApi);
  private readonly workProfiles = inject(WorkProfiles);
  private readonly forms = inject(FormDialogService);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotificationService);
  protected readonly auth = inject(AuthService);
  protected readonly roleLabels = ROLE_LABELS;
  protected readonly initials = initials;
  /** An admin stays: the website always needs one. */
  protected readonly canDeactivate = !this.auth.hasRole(Role.ADMIN);

  protected readonly account = new Loader<UserAccount | null>(null);
  protected readonly workValues = new Loader<Record<string, unknown> | null>(null);
  protected readonly work = signal<WorkProfile | null>(null);

  /** What is written on the card: icon, label and value of each field. */
  protected readonly workLines = computed(() => {
    const values = this.workValues.data();
    if (!values) return [];
    return (this.work()?.fields ?? []).map((field) => ({
      icon: ICONS[field.key] ?? 'info',
      label: field.label.replace(' (optional)', ''),
      value: values[field.key],
    }));
  });

  /** Only the companies have it (PENDING, VERIFIED, REJECTED). */
  protected readonly verification = computed(
    () => (this.workValues.data()?.['verificationStatus'] as string | undefined) ?? null,
  );

  /** Why the administrator refused the company. */
  protected readonly refusal = computed(
    () => (this.workValues.data()?.['rejectionReason'] as string | undefined) ?? null,
  );

  ngOnInit(): void {
    if (this.auth.passwordJustChanged()) this.notify.success('Password changed');
    this.load();
  }

  protected load(): void {
    this.account.load(this.api.myAccount(), (account) => {
      this.work.set(account && this.workProfiles.of(account));
      this.loadWork();
    });
  }

  protected loadWork(): void {
    const work = this.work();
    if (work) this.workValues.load(work.load());
  }

  protected editAccount(account: UserAccount): void {
    this.forms
      .open<UserAccount>({
        title: 'Edit my account',
        fields: [
          this.field('firstName', 'First name', account.firstName, 100),
          this.field('lastName', 'Last name', account.lastName, 100),
          this.field('email', 'Email', account.email, 150),
        ],
        confirmText: 'Save',
        submit: (value) => this.api.updateMyAccount(value as unknown as AccountUpdate),
      })
      .subscribe(() => {
        this.notify.success('Account saved');
        void this.auth.refresh(); // the header shows the new name
        this.load();
      });
  }

  protected editWork(work: WorkProfile): void {
    const values = this.workValues.data();
    this.forms
      .open({
        title: work.title,
        fields: work.fields.map((field) => ({
          ...field,
          value: (values?.[field.key] as string | null) ?? '',
        })),
        confirmText: 'Save',
        submit: (value) => work.save(value, values !== null),
      })
      .subscribe(() => {
        this.notify.success('Profile saved');
        this.loadWork();
      });
  }

  protected deactivate(): void {
    this.confirm
      .ask({
        title: 'Deactivate your account?',
        message:
          'You are logged out and you cannot log in any more. Your information is kept. ' +
          'Only an administrator can activate your account again.',
        confirmText: 'Deactivate my account',
        danger: true,
      })
      .subscribe((yes) => {
        if (yes) this.api.deactivateMyAccount().subscribe(() => void this.auth.logout());
      });
  }

  private field(key: string, label: string, value: string, maxLength: number) {
    return { key, label, value, maxLength, type: 'text' as const, required: true };
  }
}
