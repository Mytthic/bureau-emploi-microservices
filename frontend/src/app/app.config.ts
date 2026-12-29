import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  TitleStrategy,
  provideRouter,
  withComponentInputBinding,
  withInMemoryScrolling,
} from '@angular/router';
import { ErrorStateMatcher } from '@angular/material/core';
import { MatIconRegistry } from '@angular/material/icon';
import { MAT_FORM_FIELD_DEFAULT_OPTIONS } from '@angular/material/form-field';
import { includeBearerTokenInterceptor } from 'keycloak-angular';
import { routes } from './app.routes';
import { provideKeycloakAngular } from '@core/auth/keycloak.config';
import { httpErrorInterceptor } from '@core/api/http-error.interceptor';
import { TouchedErrorStateMatcher } from '@shared/forms/touched-error-state-matcher';
import { PageTitleStrategy } from '@core/layout/page-title.strategy';

/**
 * Everything the app needs, set up ONCE for the whole team:
 * Keycloak login, the router, HttpClient with 2 interceptors (add the token, show errors),
 * and the default look of Material components.
 */
export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideKeycloakAngular(),
    provideRouter(
      routes,
      withComponentInputBinding(),
      // A new page always opens at its top, "Back" returns to where the user was.
      withInMemoryScrolling({ scrollPositionRestoration: 'enabled' }),
    ),
    { provide: TitleStrategy, useClass: PageTitleStrategy },
    provideHttpClient(withInterceptors([includeBearerTokenInterceptor, httpErrorInterceptor])),

    // Same style for every form field in the app.
    { provide: MAT_FORM_FIELD_DEFAULT_OPTIONS, useValue: { appearance: 'outline' } },

    // Fields become red only after the user touched them (not when a form is emptied after saving).
    { provide: ErrorStateMatcher, useClass: TouchedErrorStateMatcher },

    // <mat-icon> uses the "Material Symbols Outlined" font loaded in index.html.
    provideAppInitializer(() => {
      inject(MatIconRegistry).setDefaultFontSetClass('material-symbols-outlined');
    }),
  ],
};
