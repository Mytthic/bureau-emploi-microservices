import { Component } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { EmptyState, PageHeader } from '@shared/ui';

/**
 * STARTER PAGE for MS3 application-service (port 8083).
 * Replace the content with your real screens. See CONTRIBUTING.md and the example
 * in features/reputation (MS5) to see a page that loads data from the gateway.
 */
@Component({
  selector: 'app-application-home',
  imports: [MatCardModule, MatIconModule, PageHeader, EmptyState],
  templateUrl: './application-home.html',
})
export class ApplicationHome {
  /** Gateway paths that go to application-service. */
  readonly gatewayPaths = ['/api/applications', '/api/interviews'];
}
