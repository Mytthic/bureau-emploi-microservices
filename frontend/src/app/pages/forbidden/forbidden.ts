import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { EmptyState } from '@shared/ui';

/** Shown by the authGuard when the user is logged in but does not have the right role. */
@Component({
  selector: 'app-forbidden',
  imports: [RouterLink, MatButtonModule, EmptyState],
  template: `
    <app-empty-state
      icon="lock"
      title="Access denied"
      message="Your role does not give access to this page. Log in with another account if needed."
    >
      <a matButton="filled" routerLink="/">Back to home</a>
    </app-empty-state>
  `,
})
export class Forbidden {}
