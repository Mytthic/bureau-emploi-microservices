import { Component, OnInit, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { Loader } from '@features/reputation/services/loader';
import { LoadArea } from '@features/reputation/ui';
import { EmptyState, PageHeader } from '@shared/ui';
import { InterviewCard } from '../../components/interview-card/interview-card';
import { Interview, isOpenInterview } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';

/**
 * /applications/interviews (CANDIDAT, RECRUTEUR)
 * All my interviews, whatever the application: the next ones first, then the finished ones.
 */
@Component({
  selector: 'app-my-interviews',
  imports: [
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTabsModule,
    PageHeader,
    EmptyState,
    LoadArea,
    InterviewCard,
  ],
  templateUrl: './my-interviews.html',
})
export class MyInterviews implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly titles = inject(OfferTitles);
  protected readonly isRecruiter = inject(AuthService).hasRole(Role.RECRUTEUR);

  protected readonly interviews = new Loader<Interview[]>([]);
  protected readonly next = computed(() => this.interviews.data().filter((i) => isOpenInterview(i.status)));
  /** The most recent first. */
  protected readonly finished = computed(() =>
    this.interviews
      .data()
      .filter((i) => !isOpenInterview(i.status))
      .reverse(),
  );

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.interviews.load(this.api.myInterviews(), (list) => this.titles.load(list.map((i) => i.jobOfferId)));
  }
}
