import { Component, computed, inject, signal } from '@angular/core';
import { HttpClient, HttpContext, HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { ROLE_LABELS } from '@core/auth/roles';
import { NAVIGATION } from '@core/layout/navigation';
import { filterNavigation } from '@core/layout/nav-filter';
import { SKIP_ERROR_TOAST, errorMessage } from '@core/api/http-error.interceptor';
import { environment } from '@env';
import { PageHeader } from '@shared/ui';

/** What MS0 test-service answers on GET /api/test/hello. */
interface HelloResponse {
  message: string;
  username: string;
  roles: string[];
  servedBy: string;
}

/** Landing page: welcome text, shortcuts for the user's role, and a backend check. */
@Component({
  selector: 'app-home',
  imports: [RouterLink, MatCardModule, MatButtonModule, MatIconModule, PageHeader],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
  private readonly http = inject(HttpClient);
  protected readonly auth = inject(AuthService);
  protected readonly appName = environment.appName;
  protected readonly roleLabels = ROLE_LABELS;

  /** The same links as the top menu (without "Home"), shown as cards. */
  protected readonly shortcuts = computed(() =>
    filterNavigation(NAVIGATION, this.auth.isLoggedIn(), this.auth.roles())
      .filter((section) => section.title !== 'General')
      .flatMap((section) => section.items),
  );

  protected readonly checkResult = signal<{ ok: boolean; text: string } | null>(null);
  protected readonly checking = signal(false);

  /**
   * Calls MS0 test-service through the gateway: GET /api/test/hello.
   * If it answers, the whole chain works: Keycloak -> token -> gateway -> Eureka -> service.
   */
  checkBackend(): void {
    this.checking.set(true);
    this.http
      .get<HelloResponse>(`${environment.apiUrl}/api/test/hello`, {
        context: new HttpContext().set(SKIP_ERROR_TOAST, true),
      })
      .subscribe({
        next: (hello) => {
          this.checkResult.set({ ok: true, text: `${hello.message} (${hello.servedBy})` });
          this.checking.set(false);
        },
        error: (error: HttpErrorResponse) => {
          this.checkResult.set({ ok: false, text: errorMessage(error) });
          this.checking.set(false);
        },
      });
  }
}
