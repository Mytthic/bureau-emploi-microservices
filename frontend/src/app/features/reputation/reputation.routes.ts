import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { Role } from '@core/auth/roles';
import { agentProfileGuard } from './guards/agent-profile.guard';
import { AgentProfile } from './pages/agent-profile/agent-profile';
import { Agents } from './pages/agents/agents';
import { CompanyReviews } from './pages/company-reviews/company-reviews';
import { ComplaintDetail } from './pages/complaint-detail/complaint-detail';
import { ComplaintRequests } from './pages/complaint-requests/complaint-requests';
import { Complaints } from './pages/complaints/complaints';
import { FollowUps } from './pages/follow-ups/follow-ups';
import { MyComplaintRequests } from './pages/my-complaint-requests/my-complaint-requests';
import { MyFollowUps } from './pages/my-follow-ups/my-follow-ups';
import { MyReviews } from './pages/my-reviews/my-reviews';
import { RecommendationModerationPage } from './pages/recommendation-moderation/recommendation-moderation';
import { Recommendations } from './pages/recommendations/recommendations';
import { ReputationHome } from './pages/reputation-home/reputation-home';
import { ReviewModerationPage } from './pages/review-moderation/review-moderation';

/** The agent pages: an agent also needs an active profile, the admin can only read. */
const STAFF = {
  canActivate: [authGuard, agentProfileGuard],
  data: { roles: [Role.AGENT_MEDIATION, Role.ADMIN] },
};
const CANDIDATE = { canActivate: [authGuard], data: { roles: [Role.CANDIDAT] } };

/** MS5 reputation-service: the pages of this feature (all under /reputation). */
export const REPUTATION_ROUTES: Routes = [
  // ---- any logged-in user
  { path: '', component: ReputationHome, canActivate: [authGuard, agentProfileGuard] },
  {
    path: 'company-reviews',
    component: CompanyReviews,
    canActivate: [authGuard],
    title: 'Company reviews',
  },

  // ---- candidate and recruiter
  { path: 'my-reviews', component: MyReviews, ...CANDIDATE, title: 'My reviews' },
  {
    path: 'my-complaint-requests',
    component: MyComplaintRequests,
    ...CANDIDATE,
    title: 'My requests for help',
  },
  { path: 'my-follow-ups', component: MyFollowUps, ...CANDIDATE, title: 'My follow-ups' },
  {
    path: 'recommendations',
    component: Recommendations,
    canActivate: [authGuard],
    data: { roles: [Role.CANDIDAT, Role.RECRUTEUR] },
    title: 'Recommendations',
  },

  // ---- mediation agent and admin
  {
    path: 'review-moderation',
    component: ReviewModerationPage,
    ...STAFF,
    title: 'Check the reviews',
  },
  {
    path: 'recommendation-moderation',
    component: RecommendationModerationPage,
    ...STAFF,
    title: 'Check the recommendations',
  },
  {
    path: 'complaint-requests',
    component: ComplaintRequests,
    ...STAFF,
    title: 'Complaint requests',
  },
  { path: 'complaints', component: Complaints, ...STAFF, title: 'Complaints' },
  { path: 'complaints/:id', component: ComplaintDetail, ...STAFF, title: 'Complaint' },
  { path: 'follow-ups', component: FollowUps, ...STAFF, title: 'Follow-ups' },
  {
    path: 'agent-profile',
    component: AgentProfile,
    canActivate: [authGuard],
    data: { roles: [Role.AGENT_MEDIATION] },
    title: 'My agent profile',
  },
  {
    path: 'agents',
    component: Agents,
    canActivate: [authGuard],
    data: { roles: [Role.ADMIN] },
    title: 'Mediation agents',
  },
];
