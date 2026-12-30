import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { provideNativeDateAdapter } from '@angular/material/core';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { NotificationService } from '@shared/services/notification.service';
import { ConfirmService } from '@shared/services/confirm.service';

/**
 * Living catalogue of the design: open http://localhost:4200/ui-kit.
 * Copy the pieces you need from ui-kit.html into your own pages.
 */
@Component({
  selector: 'app-ui-kit',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    MatTableModule,
    MatDatepickerModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  providers: [provideNativeDateAdapter()],
  templateUrl: './ui-kit.html',
  styleUrl: './ui-kit.scss',
})
export class UiKit {
  private readonly fb = inject(FormBuilder);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  protected readonly colors = [
    { name: 'Primary', variable: '--mat-sys-primary', text: '--mat-sys-on-primary' },
    { name: 'Secondary', variable: '--mat-sys-secondary', text: '--mat-sys-on-secondary' },
    { name: 'Tertiary', variable: '--mat-sys-tertiary', text: '--mat-sys-on-tertiary' },
    { name: 'Success', variable: '--app-success', text: '--mat-sys-on-primary' },
    { name: 'Warning', variable: '--app-warning', text: '--mat-sys-on-primary' },
    { name: 'Error', variable: '--mat-sys-error', text: '--mat-sys-on-error' },
  ];

  protected readonly statuses = [
    'PENDING',
    'UNDER_REVIEW',
    'PUBLISHED',
    'APPROVED',
    'REJECTED',
    'DISPUTED',
    'OPEN',
    'CLOSED',
  ];

  /** Example of a reactive form with validation. */
  protected readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(100)]],
    city: ['Tunis', Validators.required],
    contract: ['CDI'],
    startDate: [null as Date | null],
    description: [''],
  });

  protected readonly rows = [
    { title: 'Java developer', company: 'TechCorp', status: 'PUBLISHED' },
    { title: 'Data analyst', company: 'DataLab', status: 'PENDING' },
    { title: 'Angular intern', company: 'WebStudio', status: 'CLOSED' },
  ];
  protected readonly columns = ['title', 'company', 'status'];

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.form.markAllAsDirty();
      this.notify.error('Please fix the fields in red.');
      return;
    }
    this.notify.success('Form is valid: ' + JSON.stringify(this.form.getRawValue()));
  }

  askConfirm(): void {
    this.confirm
      .ask({
        title: 'Delete this offer?',
        message: 'This cannot be undone.',
        confirmText: 'Delete',
        danger: true,
      })
      .subscribe((yes) => (yes ? this.notify.success('Deleted') : this.notify.info('Cancelled')));
  }

  showError(): void {
    this.notify.error('Example of an error message');
  }
}
