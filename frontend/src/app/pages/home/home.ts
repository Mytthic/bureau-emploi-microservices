import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { ROLE_LABELS } from '@core/auth/roles';
import { NAVIGATION } from '@core/layout/navigation';
import { filterNavigation } from '@core/layout/nav-filter';
import { environment } from '@env';
import { PageHeader } from '@shared/ui';

/** Landing page: welcome text and shortcuts for the user's role. */
@Component({
  selector: 'app-home',
  imports: [RouterLink, MatCardModule, MatButtonModule, MatIconModule, PageHeader],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
  protected readonly auth = inject(AuthService);
  protected readonly appName = environment.appName;
  protected readonly roleLabels = ROLE_LABELS;

  /** The same links as the top menu (without "Home"), shown as cards. */
  protected readonly shortcuts = computed(() =>
    filterNavigation(NAVIGATION, this.auth.isLoggedIn(), this.auth.roles())
      .filter((section) => section.title !== 'General')
      .flatMap((section) => section.items),
  );
}
