import { Component } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { EmptyState, PageHeader } from '@shared/ui';

/**
 * STARTER PAGE for MS1 candidate-service (port 8081).
 * Replace the content with your real screens. See CONTRIBUTING.md and the example
 * in features/reputation (MS5) to see a page that loads data from the gateway.
 */
@Component({
  selector: 'app-candidate-home',
  imports: [MatCardModule, MatIconModule, PageHeader, EmptyState],
  templateUrl: './candidate-home.html',
})
export class CandidateHome {
  /** Gateway paths that go to candidate-service. */
  readonly gatewayPaths = ['/api/candidates', '/api/skills'];
}
