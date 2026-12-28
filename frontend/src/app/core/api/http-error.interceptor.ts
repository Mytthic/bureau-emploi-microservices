import { HttpContextToken, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { NotificationService } from '@shared/services/notification.service';

/**
 * Set this to true on a request if YOUR page shows the error itself:
 *   this.http.get(url, { context: new HttpContext().set(SKIP_ERROR_TOAST, true) })
 */
export const SKIP_ERROR_TOAST = new HttpContextToken<boolean>(() => false);

/**
 * Shows a short message at the bottom of the screen when a backend call fails,
 * so every team member gets the same error messages for free.
 * The error is still passed on, so your component can react to it too.
 */
export const httpErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const notify = inject(NotificationService);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      if (!req.context.get(SKIP_ERROR_TOAST)) {
        notify.error(errorMessage(error));
      }
      return throwError(() => error);
    }),
  );
};

/** Turns an HTTP error into a sentence a user can understand. */
export function errorMessage(error: HttpErrorResponse): string {
  // Spring Boot errors usually have { message } or { detail } (ProblemDetail).
  const body = error.error as { message?: string; detail?: string } | null;
  const serverMessage = body?.detail || body?.message;

  switch (error.status) {
    case 0:
      return 'Cannot reach the server. Is the API Gateway running on port 8080?';
    case 400:
      return serverMessage || 'Some fields are not valid.';
    case 401:
      return 'Your session has expired. Please log in again.';
    case 403:
      return 'You do not have the right role for this action.';
    case 404:
      return serverMessage || 'Not found.';
    case 409:
      return serverMessage || 'This action is not allowed in the current state.';
    case 503:
      return 'This service is not available yet (not started, or not yet registered in Eureka).';
    default:
      return serverMessage || `Unexpected error (${error.status}).`;
  }
}
