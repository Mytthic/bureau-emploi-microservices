import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatDividerModule } from '@angular/material/divider';
import { AuthService } from '@core/auth/auth.service';
import { ROLE_LABELS } from '@core/auth/roles';
import { NAVIGATION } from '../navigation';
import { filterNavigation } from '../nav-filter';
import { environment } from '@env';

/**
 * Top bar of the website: logo, main menu, and login / user menu on the right.
 * The menu only shows the links the current user may see (see core/layout/navigation.ts).
 * On a phone the links move into a "menu" button.
 */
@Component({
  selector: 'app-header',
  imports: [
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatDividerModule,
  ],
  templateUrl: './header.html',
  styleUrl: './header.scss',
})
export class Header {
  protected readonly auth = inject(AuthService);
  protected readonly appName = environment.appName;
  protected readonly roleLabels = ROLE_LABELS;

  /** The sections of the menu the user may see. */
  protected readonly sections = computed(() =>
    filterNavigation(NAVIGATION, this.auth.isLoggedIn(), this.auth.roles()),
  );

  /** "Ahmed Ben Ali" -> "AB" for the round avatar. */
  initials(): string {
    const parts = this.auth.fullName().split(/\s+/).filter(Boolean);
    return (
      parts
        .slice(0, 2)
        .map((p) => p[0].toUpperCase())
        .join('') || '?'
    );
  }
}
