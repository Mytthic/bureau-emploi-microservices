import { Component } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { EmptyState, PageHeader } from '@shared/ui';

/**
 * STARTER PAGE for MS4 training-service (port 8084).
 * Replace the content with your real screens. See CONTRIBUTING.md and the example
 * in features/reputation (MS5) to see a page that loads data from the gateway.
 */
@Component({
  selector: 'app-training-home',
  imports: [MatCardModule, MatIconModule, PageHeader, EmptyState],
  templateUrl: './training-home.html',
})
export class TrainingHome {
  /** Gateway paths that go to training-service. */
  readonly gatewayPaths = [
    '/api/trainings',
    '/api/sessions',
    '/api/enrollments',
    '/api/certificates',
    '/api/trainers',
  ];
}
