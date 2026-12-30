import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { JobOffer } from '../../models/job-offer.model';
import { Apply } from '../../services/apply';

/** Candidate: "Apply" or "Already applied". Visitor: "Log in to apply". Nothing for the other roles. */
@Component({
  selector: 'app-apply-button',
  imports: [RouterLink, MatButtonModule, MatIconModule],
  template: `
    @if (isCandidate) {
      @if (apply.applied().has(job().id)) {
        <a matButton="outlined" routerLink="/applications/mine"><mat-icon>check</mat-icon> Already applied</a>
      } @else {
        <button matButton="filled" (click)="apply.open(job())"><mat-icon>send</mat-icon> Apply</button>
      }
    } @else if (!auth.isLoggedIn()) {
      <button matButton="filled" (click)="auth.login('/jobs/' + job().id)">
        <mat-icon>login</mat-icon> Log in to apply
      </button>
    }
  `,
})
export class ApplyButton {
  protected readonly auth = inject(AuthService);
  protected readonly apply = inject(Apply);
  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);

  readonly job = input.required<JobOffer>();
}
