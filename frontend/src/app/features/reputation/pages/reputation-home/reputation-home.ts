import { Component, OnInit, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { PageHeader } from '@shared/ui';
import { Dashboard } from '../../models/agent.model';
import { Loader } from '../../services/loader';
import { MyIdentity } from '../../services/my-identity';
import { ReputationApi } from '../../services/reputation.api';
import { LoadArea, Reference } from '../../ui';

interface OverviewCard {
  icon: string;
  title: string;
  text: string;
  route: string;
  /** Page opened with this filter already selected. */
  filter?: string;
  count?: number;
}

/**
 * First page of MS5. The mediation agent sees her dashboard (GET /api/mediation/dashboard),
 * the other roles see what they can do.
 */
@Component({
  selector: 'app-reputation-home',
  imports: [
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    PageHeader,
    LoadArea,
    Reference,
  ],
  templateUrl: './reputation-home.html',
  styleUrl: './reputation-home.scss',
})
export class ReputationHome implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly auth = inject(AuthService);
  private readonly identity = inject(MyIdentity);

  protected readonly isAgent = this.auth.hasRole(Role.AGENT_MEDIATION);
  protected readonly dashboard = new Loader<Dashboard | null>(null);

  /** The id that the user gives to other people (see MyIdentity). */
  protected readonly myReference = this.auth.hasRole(Role.CANDIDAT)
    ? {
        title: 'My candidate reference',
        text: 'Give it to a former manager or colleague who wants to recommend you.',
        value: this.identity.candidateId(),
      }
    : this.auth.hasRole(Role.RECRUTEUR)
      ? {
          title: 'My company reference',
          text: 'Your employees need it to write a review about your company.',
          value: this.identity.companyId(),
        }
      : null;

  protected readonly cards = computed<OverviewCard[]>(() => {
    const counts = this.dashboard.data();
    return this.isAgent ? (counts ? this.agentCards(counts) : []) : this.roleCards();
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    if (this.isAgent) this.dashboard.load(this.api.dashboard());
  }

  private agentCards(d: Dashboard): OverviewCard[] {
    return [
      {
        icon: 'reviews',
        title: 'Reviews to check',
        text: 'New or contested reviews',
        route: '/reputation/review-moderation',
        count: d.reviewsToModerate,
      },
      {
        icon: 'recommend',
        title: 'Recommendations to check',
        text: 'New or contested recommendations',
        route: '/reputation/recommendation-moderation',
        count: d.recommendationsToModerate,
      },
      {
        icon: 'mark_email_unread',
        title: 'New complaint requests',
        text: 'Nobody has taken them yet',
        route: '/reputation/complaint-requests',
        filter: 'SUBMITTED',
        count: d.newComplaintRequests,
      },
      {
        icon: 'plagiarism',
        title: 'My requests under review',
        text: 'Waiting for your decision',
        route: '/reputation/complaint-requests',
        filter: 'UNDER_REVIEW',
        count: d.myRequestsUnderReview,
      },
      {
        icon: 'gavel',
        title: 'My open complaints',
        text: 'Open or in mediation',
        route: '/reputation/complaints',
        count: d.myOpenComplaints,
      },
      {
        icon: 'how_to_reg',
        title: 'Hires to confirm',
        text: 'Check that the person really started',
        route: '/reputation/follow-ups',
        filter: 'PENDING_CONFIRMATION',
        count: d.followUpsToConfirm,
      },
      {
        icon: 'work_history',
        title: 'My active follow-ups',
        text: 'People you follow in their new job',
        route: '/reputation/follow-ups',
        filter: 'ACTIVE',
        count: d.myActiveFollowUps,
      },
    ];
  }

  private roleCards(): OverviewCard[] {
    const cards: OverviewCard[] = [];
    if (this.auth.hasRole(Role.CANDIDAT)) {
      cards.push(
        {
          icon: 'rate_review',
          title: 'My reviews',
          text: 'Write about a company where you worked and follow your reviews.',
          route: '/reputation/my-reviews',
        },
        {
          icon: 'support_agent',
          title: 'Ask for help',
          text: 'A problem at work? Send a request to a mediation agent.',
          route: '/reputation/my-complaint-requests',
        },
        {
          icon: 'work_history',
          title: 'My follow-ups',
          text: 'The support you get after being hired.',
          route: '/reputation/my-follow-ups',
        },
      );
    }
    if (this.auth.hasAnyRole([Role.CANDIDAT, Role.RECRUTEUR])) {
      cards.push({
        icon: 'recommend',
        title: 'Recommendations',
        text: 'Recommend a candidate, or read the recommendations.',
        route: '/reputation/recommendations',
      });
    }
    if (this.auth.hasRole(Role.ADMIN)) {
      cards.push(
        {
          icon: 'badge',
          title: 'Mediation agents',
          text: 'Activate or deactivate the agents.',
          route: '/reputation/agents',
        },
        {
          icon: 'gavel',
          title: 'Complaints',
          text: 'Read all the complaints and their mediation log.',
          route: '/reputation/complaints',
        },
      );
    }
    cards.push({
      icon: 'apartment',
      title: 'Company reviews',
      text: 'Read what verified employees say about a company.',
      route: '/reputation/company-reviews',
    });
    return cards;
  }
}
