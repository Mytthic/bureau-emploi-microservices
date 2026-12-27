import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { EmptyState } from '@shared/ui';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink, MatButtonModule, EmptyState],
  template: `
    <app-empty-state
      icon="travel_explore"
      title="Page not found"
      message="This page does not exist."
    >
      <a matButton="filled" routerLink="/">Back to home</a>
    </app-empty-state>
  `,
})
export class NotFound {}
