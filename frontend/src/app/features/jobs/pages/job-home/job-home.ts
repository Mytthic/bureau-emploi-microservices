import { Component } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { EmptyState, PageHeader } from '@shared/ui';

/**
 * STARTER PAGE for MS2 job-service (port 8082).
 * Replace the content with your real screens. See CONTRIBUTING.md and the example
 * in features/reputation (MS5) to see a page that loads data from the gateway.
 */
@Component({
  selector: 'app-job-home',
  imports: [MatCardModule, MatIconModule, PageHeader, EmptyState],
  templateUrl: './job-home.html',
})
export class JobHome {
  /** Gateway paths that go to job-service. */
  readonly gatewayPaths = ['/api/jobs', '/api/recruiters'];
}
