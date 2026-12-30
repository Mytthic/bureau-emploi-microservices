import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { ApiService, ListOrPage, QueryParams, asList } from '@core/api/api.service';
import { Agent, AgentCreate, Dashboard } from '../models/agent.model';
import {
  Complaint,
  ComplaintRequest,
  ComplaintRequestCreate,
  ComplaintStatus,
  ComplaintType,
  MediationAction,
  MediationActionCreate,
} from '../models/complaint.model';
import { FollowUp, FollowUpStatus, MyFollowUp } from '../models/follow-up.model';
import {
  Recommendation,
  RecommendationCreate,
  RecommendationView,
  SignedRecommendation,
} from '../models/recommendation.model';
import {
  CompanyReview,
  ModerationDecision,
  PublicReview,
  ReviewCreate,
  ReviewModeration,
  VisibleReview,
} from '../models/review.model';

/**
 * All calls to MS5 reputation-service, in one place.
 * Pages call these methods and never write URLs themselves.
 * The roles in the comments are the ones checked by the Java controllers.
 */
@Injectable({ providedIn: 'root' })
export class ReputationApi {
  private readonly api = inject(ApiService);

  // ---------------------------------------------------------------- company reviews

  /** CANDIDAT: the reviews I wrote. */
  myReviews(): Observable<CompanyReview[]> {
    return this.list('/api/reviews/me');
  }

  /** CANDIDAT: write a review (it stays PENDING until an agent checks it). */
  createReview(body: ReviewCreate): Observable<CompanyReview> {
    return this.api.post('/api/reviews', body);
  }

  /** CANDIDAT: correct my review while it is waiting, or after a refusal. */
  updateReview(id: string, body: Omit<ReviewCreate, 'recruiterId'>): Observable<CompanyReview> {
    return this.api.put(`/api/reviews/${id}`, body);
  }

  /** Public: the visible reviews of one company. */
  companyReviews(recruiterId: string): Observable<VisibleReview[]> {
    return this.list(`/api/reviews/company/${recruiterId}`);
  }

  /** AGENT_MEDIATION, ADMIN: all the reviews. */
  allReviews(): Observable<CompanyReview[]> {
    return this.list('/api/reviews');
  }

  /** AGENT_MEDIATION: publish or reject. */
  moderateReview(id: string, body: ReviewModeration): Observable<CompanyReview> {
    return this.api.post(`/api/reviews/${id}/moderate`, body);
  }

  /** RECRUTEUR: contest a published review. */
  disputeReview(id: string, reason: string): Observable<PublicReview> {
    return this.api.post(`/api/reviews/${id}/dispute`, { reason });
  }

  /** RECRUTEUR: public reply of the company. */
  replyToReview(id: string, response: string): Observable<PublicReview> {
    return this.api.post(`/api/reviews/${id}/response`, { response });
  }

  // ---------------------------------------------------------------- recommendations

  /** CANDIDAT: the recommendations about me. */
  recommendationsAboutMe(): Observable<SignedRecommendation[]> {
    return this.list('/api/recommendations/me');
  }

  /** CANDIDAT, RECRUTEUR: the recommendations I wrote. */
  recommendationsWritten(): Observable<Recommendation[]> {
    return this.list('/api/recommendations/written');
  }

  /** RECRUTEUR, AGENT_MEDIATION, ADMIN: the approved recommendations of a candidate. */
  recommendationsOf(candidateId: string): Observable<SignedRecommendation[]> {
    return this.list(`/api/recommendations/candidate/${candidateId}`);
  }

  /** CANDIDAT, RECRUTEUR: recommend a candidate. */
  createRecommendation(body: RecommendationCreate): Observable<Recommendation> {
    return this.api.post('/api/recommendations', body);
  }

  /** CANDIDAT: contest an approved recommendation about me. */
  disputeRecommendation(id: string, reason: string): Observable<RecommendationView> {
    return this.api.post(`/api/recommendations/${id}/dispute`, { reason });
  }

  /** AGENT_MEDIATION, ADMIN: all the recommendations. */
  allRecommendations(): Observable<Recommendation[]> {
    return this.list('/api/recommendations');
  }

  /** AGENT_MEDIATION: approve or reject. */
  moderateRecommendation(
    id: string,
    decision: ModerationDecision,
    note?: string,
  ): Observable<Recommendation> {
    return this.api.post(`/api/recommendations/${id}/moderate`, { decision, note });
  }

  // ---------------------------------------------------------------- complaint requests

  /** CANDIDAT: my requests, with the status of the complaint opened from them. */
  myComplaintRequests(): Observable<ComplaintRequest[]> {
    return this.list('/api/complaint-requests/me');
  }

  /** CANDIDAT: ask the mediation agents for help. */
  createComplaintRequest(body: ComplaintRequestCreate): Observable<ComplaintRequest> {
    return this.api.post('/api/complaint-requests', body);
  }

  /** AGENT_MEDIATION, ADMIN: all the requests. */
  allComplaintRequests(): Observable<ComplaintRequest[]> {
    return this.list('/api/complaint-requests');
  }

  /** AGENT_MEDIATION: take the request (I become the agent in charge). */
  takeComplaintRequest(id: string): Observable<ComplaintRequest> {
    return this.api.post(`/api/complaint-requests/${id}/review`);
  }

  /** AGENT_MEDIATION: accept the request, which opens the official complaint. */
  approveComplaintRequest(id: string, type: ComplaintType): Observable<Complaint> {
    return this.api.post(`/api/complaint-requests/${id}/approve`, { type });
  }

  /** AGENT_MEDIATION: refuse the request, with a reason. */
  rejectComplaintRequest(id: string, reason: string): Observable<ComplaintRequest> {
    return this.api.post(`/api/complaint-requests/${id}/reject`, { reason });
  }

  // ---------------------------------------------------------------- complaints and mediation

  /** AGENT_MEDIATION: my complaints. ADMIN: all of them. */
  complaints(status?: ComplaintStatus): Observable<Complaint[]> {
    return this.list('/api/complaints', { status });
  }

  complaint(id: string): Observable<Complaint> {
    return this.api.get(`/api/complaints/${id}`);
  }

  /** The mediation log, oldest action first. */
  complaintActions(id: string): Observable<MediationAction[]> {
    return this.list(`/api/complaints/${id}/actions`);
  }

  /** AGENT_MEDIATION: log an intervention (the first one starts the mediation). */
  addComplaintAction(id: string, body: MediationActionCreate): Observable<MediationAction> {
    return this.api.post(`/api/complaints/${id}/actions`, body);
  }

  resolveComplaint(id: string, resolution: string): Observable<Complaint> {
    return this.api.post(`/api/complaints/${id}/resolve`, { resolution });
  }

  escalateComplaint(id: string, escalatedTo: string, reason: string): Observable<Complaint> {
    return this.api.post(`/api/complaints/${id}/escalate`, { escalatedTo, reason });
  }

  // ---------------------------------------------------------------- follow-ups after hiring

  /** CANDIDAT: my follow-ups. */
  myFollowUps(): Observable<MyFollowUp[]> {
    return this.list('/api/follow-ups/me');
  }

  /** AGENT_MEDIATION, ADMIN. */
  followUps(status?: FollowUpStatus): Observable<FollowUp[]> {
    return this.list('/api/follow-ups', { status });
  }

  confirmHire(id: string, notes?: string): Observable<FollowUp> {
    return this.api.post(`/api/follow-ups/${id}/confirm-hire`, { notes });
  }

  /** The person never started the job: the follow-up is closed. */
  notStarted(id: string, notes?: string): Observable<FollowUp> {
    return this.api.post(`/api/follow-ups/${id}/not-started`, { notes });
  }

  closeFollowUp(id: string, notes?: string): Observable<FollowUp> {
    return this.api.post(`/api/follow-ups/${id}/close`, { notes });
  }

  // ---------------------------------------------------------------- agents and dashboard

  /** AGENT_MEDIATION, ADMIN. */
  agents(): Observable<Agent[]> {
    return this.list('/api/agents');
  }

  /** AGENT_MEDIATION: create my own profile (needed before any agent work). */
  createMyAgentProfile(body: AgentCreate): Observable<Agent> {
    return this.api.post('/api/agents/me', body);
  }

  /** AGENT_MEDIATION: change my own profile. */
  updateMyAgentProfile(body: AgentCreate): Observable<Agent> {
    return this.api.put('/api/agents/me', body);
  }

  /** ADMIN. */
  setAgentActive(id: string, active: boolean): Observable<Agent> {
    return this.api.patch(`/api/agents/${id}/active`, { active });
  }

  /** ADMIN: give all the open cases of an agent to another one. */
  transferCases(fromAgentId: string, agentId: string): Observable<Agent> {
    return this.api.post(`/api/agents/${fromAgentId}/transfer`, { agentId });
  }

  /** AGENT_MEDIATION: what is waiting for me. */
  dashboard(): Observable<Dashboard> {
    return this.api.get('/api/mediation/dashboard');
  }

  private list<T>(path: string, params?: QueryParams): Observable<T[]> {
    return this.api.get<ListOrPage<T>>(path, params).pipe(map(asList));
  }
}
