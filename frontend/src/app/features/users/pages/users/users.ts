import { DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { AuthService } from '@core/auth/auth.service';
import { ALL_ROLES, ROLE_LABELS, Role } from '@core/auth/roles';
import { Loader } from '@features/reputation/services/loader';
import { FormDialogService, LoadArea } from '@features/reputation/ui';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { NewAccount, UserAccount } from '../../user.model';
import { UsersApi } from '../../users.api';

/** ADMIN: all the accounts. Search, create, change the role, block. */
@Component({
  selector: 'app-users',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    MatTableModule,
    PageHeader,
    EmptyState,
    StatusBadge,
    LoadArea,
  ],
  templateUrl: './users.html',
  styleUrl: './users.scss',
})
export class Users implements OnInit {
  private readonly api = inject(UsersApi);
  private readonly auth = inject(AuthService);
  private readonly confirm = inject(ConfirmService);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  protected readonly users = new Loader<UserAccount[]>([]);
  protected readonly columns = ['name', 'email', 'role', 'status', 'lastChange', 'actions'];
  protected readonly roles = ALL_ROLES.map((role) => ({ value: role, label: ROLE_LABELS[role] }));
  protected readonly filters = inject(FormBuilder).nonNullable.group({ search: '', role: '' });

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.users.load(this.api.list(this.filters.getRawValue()));
  }

  protected roleLabel(user: UserAccount): string {
    return user.role ? ROLE_LABELS[user.role] : 'None';
  }

  /** Blocked by the admin, or closed by the user: not the same thing for the admin who looks at it. */
  protected statusOf(user: UserAccount): string {
    if (user.enabled) return 'ACTIVE';
    return user.lastChange?.action === 'Deactivated by the user' ? 'DEACTIVATED' : 'BLOCKED';
  }

  /** The admin cannot block themselves or change their own role (user-service refuses it too). */
  protected isMe(user: UserAccount): boolean {
    return user.id === this.auth.userId();
  }

  protected create(): void {
    const text = (key: string, label: string, maxLength: number, hint?: string) => ({
      key,
      label,
      maxLength,
      hint,
      type: 'text' as const,
      required: true,
    });
    this.forms
      .open({
        title: 'New account',
        fields: [
          { key: 'role', label: 'Role', type: 'select', required: true, options: this.roles },
          text('firstName', 'First name', 100),
          text('lastName', 'Last name', 100),
          text('email', 'Email', 150),
          text('username', 'Username', 30, '3 to 30 letters without accents, digits, or . _ -'),
          text('password', 'First password', 100, 'The user must change it at the first login'),
        ],
        confirmText: 'Create',
        submit: (value) => this.api.create(value as unknown as NewAccount),
      })
      .subscribe(() => this.done('Account created'));
  }

  protected changeRole(user: UserAccount): void {
    this.forms
      .open({
        title: `Role of ${user.firstName} ${user.lastName}`,
        message: 'The user must log in again to get the new role.',
        fields: [
          {
            key: 'role',
            label: 'Role',
            type: 'select',
            required: true,
            options: this.roles,
            value: user.role ?? '',
          },
        ],
        confirmText: 'Change the role',
        submit: (value) => this.api.setRole(user.id, value['role'] as Role),
      })
      .subscribe(() => this.done('Role changed'));
  }

  protected block(user: UserAccount): void {
    this.confirm
      .ask({
        title: `Block ${user.firstName} ${user.lastName}?`,
        message: 'This user cannot log in until you unblock the account.',
        confirmText: 'Block',
        danger: true,
      })
      .subscribe((yes) => {
        if (yes) this.setEnabled(user, false);
      });
  }

  protected setEnabled(user: UserAccount, enabled: boolean): void {
    this.api
      .setEnabled(user.id, enabled)
      .subscribe(() => this.done(enabled ? 'Account active again' : 'Account blocked'));
  }

  protected delete(user: UserAccount): void {
    this.confirm
      .ask({
        title: `Delete ${user.firstName} ${user.lastName} for ever?`,
        message:
          'This cannot be undone. The dossier of a candidate is erased (CV, phone, diplomas) and the ' +
          'published offers of a recruiter are closed. Applications, reviews and certificates stay in the history.',
        confirmText: 'Delete',
        danger: true,
      })
      .subscribe((yes) => {
        if (yes) this.api.delete(user.id).subscribe(() => this.done('Account deleted'));
      });
  }

  private done(message: string): void {
    this.notify.success(message);
    this.load();
  }
}
