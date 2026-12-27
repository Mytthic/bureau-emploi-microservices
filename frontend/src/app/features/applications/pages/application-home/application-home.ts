import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { EmptyState, PageHeader } from '@shared/ui';

/**
 * /applications: entry page of MS3, shows what the logged-in user can do.
 * Candidates go to "My applications"; recruiter and admin screens come next.
 */
@Component({
  selector: 'app-application-home',
  imports: [RouterLink, MatButtonModule, MatCardModule, MatIconModule, PageHeader, EmptyState],
  templateUrl: './application-home.html',
})
export class ApplicationHome {
  private readonly auth = inject(AuthService);
  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);
  protected readonly isRecruiter = this.auth.hasRole(Role.RECRUTEUR);
  protected readonly isAdmin = this.auth.hasRole(Role.ADMIN);
}
