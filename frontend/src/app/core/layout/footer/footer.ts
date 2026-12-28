import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { NAVIGATION } from '../navigation';
import { filterNavigation } from '../nav-filter';
import { environment } from '@env';

/** Bottom of every page: short description, the same links as the menu, and a copyright line. */
@Component({
  selector: 'app-footer',
  imports: [RouterLink, MatIconModule],
  templateUrl: './footer.html',
  styleUrl: './footer.scss',
})
export class Footer {
  private readonly auth = inject(AuthService);
  protected readonly appName = environment.appName;
  protected readonly year = new Date().getFullYear();

  protected readonly links = computed(() =>
    filterNavigation(NAVIGATION, this.auth.isLoggedIn(), this.auth.roles()).flatMap(
      (section) => section.items,
    ),
  );
}
