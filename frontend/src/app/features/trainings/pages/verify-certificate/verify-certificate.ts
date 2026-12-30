import { Component, OnInit, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { errorMessage } from '@core/api/http-error.interceptor';
import { NotificationService } from '@shared/services/notification.service';
import { PageHeader } from '@shared/ui';
import { Verification } from '../../models/training.model';
import { TrainingsApi } from '../../services/trainings.api';

/** Everyone, even without an account: is this certificate real? */
@Component({
  selector: 'app-verify-certificate',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    PageHeader,
  ],
  templateUrl: './verify-certificate.html',
  styleUrl: './verify-certificate.scss',
})
export class VerifyCertificate implements OnInit {
  /** /trainings/verify?code=... : the QR code of the certificate, or a link of a dossier. */
  readonly fromUrl = input<string>(undefined, { alias: 'code' });

  private readonly api = inject(TrainingsApi);
  private readonly notify = inject(NotificationService);

  protected readonly code = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(/\S/)],
  });
  /** (ngSubmit) only works on a form linked to a FormGroup. */
  protected readonly form = new FormGroup({ code: this.code });
  protected readonly busy = signal(false);
  protected readonly result = signal<Verification | null>(null);
  protected readonly unknown = signal(false);

  ngOnInit(): void {
    const code = this.fromUrl();
    if (code) {
      this.code.setValue(code);
      this.check();
    }
  }

  check(): void {
    if (this.code.invalid) {
      this.code.markAsTouched();
      this.code.markAsDirty();
      return;
    }
    this.busy.set(true);
    this.result.set(null);
    this.unknown.set(false);
    this.api.verify(this.code.value.trim()).subscribe({
      next: (result) => {
        this.result.set(result);
        this.busy.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.unknown.set(error.status === 404);
        if (error.status !== 404) this.notify.error(errorMessage(error));
        this.busy.set(false);
      },
    });
  }
}
