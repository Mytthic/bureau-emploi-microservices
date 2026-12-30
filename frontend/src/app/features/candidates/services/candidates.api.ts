import { HttpClient, HttpContext, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of, throwError } from 'rxjs';
import { ApiService, ListOrPage, asList } from '@core/api/api.service';
import { SKIP_ERROR_TOAST } from '@core/api/http-error.interceptor';
import { environment } from '@env';
import {
  CandidateListItem,
  CandidateProfileSummary,
  CandidateRequest,
  CandidateResponse,
  CandidateSkillRequest,
  CandidateSkillResponse,
  CandidateSkillUpdateRequest,
  CandidateUpdateRequest,
  CompletionResponse,
  CvResponse,
  DiplomaRequest,
  DiplomaResponse,
  ExperienceRequest,
  ExperienceResponse,
  JobPreferenceRequest,
  JobPreferenceResponse,
  SkillResponse,
} from '../models/candidate.model';

/**
 * All HTTP calls to MS1 candidate-service through the API Gateway (port 8080).
 */
@Injectable({ providedIn: 'root' })
export class CandidatesApi {
  private readonly api = inject(ApiService);
  private readonly http = inject(HttpClient);

  // ----- Candidate profile (CANDIDAT) -----

  getMyProfileOptional(): Observable<CandidateResponse | null> {
    return this.http
      .get<CandidateResponse>(`${environment.apiUrl}/api/candidates/me`, {
        context: new HttpContext().set(SKIP_ERROR_TOAST, true),
      })
      .pipe(
        catchError((err: HttpErrorResponse) => (err.status === 404 ? of(null) : throwError(() => err))),
      );
  }

  createProfile(body: CandidateRequest): Observable<CandidateResponse> {
    return this.api.post<CandidateResponse>('/api/candidates/me', body);
  }

  updateProfile(body: CandidateUpdateRequest): Observable<CandidateResponse> {
    return this.api.patch<CandidateResponse>('/api/candidates/me', body);
  }

  /** My dossier as the recruiters see it. */
  getMyProfileSummary(): Observable<CandidateProfileSummary> {
    return this.api.get<CandidateProfileSummary>('/api/candidates/me/profile');
  }

  getCompletion(): Observable<CompletionResponse> {
    return this.api.get<CompletionResponse>('/api/candidates/me/completion');
  }

  // ----- CVs (CANDIDAT) -----

  listCvs(): Observable<CvResponse[]> {
    return this.api.get<ListOrPage<CvResponse>>('/api/candidates/me/cvs').pipe(map(asList));
  }

  uploadCv(file: File): Observable<CvResponse> {
    const formData = new FormData();
    formData.append('file', file);
    return this.api.post<CvResponse>('/api/candidates/me/cvs', formData);
  }

  setPrimaryCv(id: string): Observable<CvResponse> {
    return this.api.patch<CvResponse>(`/api/candidates/me/cvs/${id}/primary`);
  }

  deleteCv(id: string): Observable<void> {
    return this.api.delete<void>(`/api/candidates/me/cvs/${id}`);
  }

  downloadCv(id: string): Observable<HttpResponse<Blob>> {
    return this.download(`/api/candidates/me/cvs/${id}/download`);
  }

  private download(path: string): Observable<HttpResponse<Blob>> {
    return this.http.get(environment.apiUrl + path, { responseType: 'blob', observe: 'response' });
  }

  // ----- Diplomas (CANDIDAT) -----

  listDiplomas(): Observable<DiplomaResponse[]> {
    return this.api.get<ListOrPage<DiplomaResponse>>('/api/candidates/me/diplomas').pipe(map(asList));
  }

  addDiploma(body: DiplomaRequest): Observable<DiplomaResponse> {
    return this.api.post<DiplomaResponse>('/api/candidates/me/diplomas', body);
  }

  updateDiploma(id: string, body: DiplomaRequest): Observable<DiplomaResponse> {
    return this.api.put<DiplomaResponse>(`/api/candidates/me/diplomas/${id}`, body);
  }

  deleteDiploma(id: string): Observable<void> {
    return this.api.delete<void>(`/api/candidates/me/diplomas/${id}`);
  }

  // ----- Experiences (CANDIDAT) -----

  listExperiences(): Observable<ExperienceResponse[]> {
    return this.api
      .get<ListOrPage<ExperienceResponse>>('/api/candidates/me/experiences')
      .pipe(map(asList));
  }

  addExperience(body: ExperienceRequest): Observable<ExperienceResponse> {
    return this.api.post<ExperienceResponse>('/api/candidates/me/experiences', body);
  }

  updateExperience(id: string, body: ExperienceRequest): Observable<ExperienceResponse> {
    return this.api.put<ExperienceResponse>(`/api/candidates/me/experiences/${id}`, body);
  }

  deleteExperience(id: string): Observable<void> {
    return this.api.delete<void>(`/api/candidates/me/experiences/${id}`);
  }

  // ----- Candidate skills (CANDIDAT) -----

  listMySkills(): Observable<CandidateSkillResponse[]> {
    return this.api
      .get<ListOrPage<CandidateSkillResponse>>('/api/candidates/me/skills')
      .pipe(map(asList));
  }

  addMySkill(body: CandidateSkillRequest): Observable<CandidateSkillResponse> {
    return this.api.post<CandidateSkillResponse>('/api/candidates/me/skills', body);
  }

  updateMySkill(skillId: string, body: CandidateSkillUpdateRequest): Observable<CandidateSkillResponse> {
    return this.api.put<CandidateSkillResponse>(`/api/candidates/me/skills/${skillId}`, body);
  }

  removeMySkill(skillId: string): Observable<void> {
    return this.api.delete<void>(`/api/candidates/me/skills/${skillId}`);
  }

  // ----- Job preferences (CANDIDAT) -----

  getMyPreferencesOptional(): Observable<JobPreferenceResponse | null> {
    return this.http
      .get<JobPreferenceResponse>(`${environment.apiUrl}/api/candidates/me/preferences`, {
        context: new HttpContext().set(SKIP_ERROR_TOAST, true),
      })
      .pipe(
        catchError((err: HttpErrorResponse) => (err.status === 404 ? of(null) : throwError(() => err))),
      );
  }

  savePreferences(body: JobPreferenceRequest): Observable<JobPreferenceResponse> {
    return this.api.put<JobPreferenceResponse>('/api/candidates/me/preferences', body);
  }

  // ----- Known skills, suggested while the candidate types -----

  listKnownSkills(): Observable<SkillResponse[]> {
    return this.api.get<ListOrPage<SkillResponse>>('/api/skills').pipe(map(asList));
  }

  // ----- Authorized consultation (RECRUTEUR, AGENT_MEDIATION, ADMIN) -----

  listCandidates(): Observable<CandidateListItem[]> {
    return this.api.get<ListOrPage<CandidateListItem>>('/api/candidates').pipe(map(asList));
  }

  /** The id of the dossier (directory) or of the user (application). */
  getCandidateProfile(candidateId: string): Observable<CandidateProfileSummary> {
    return this.api.get<CandidateProfileSummary>(`/api/candidates/${candidateId}/profile`);
  }

  downloadPrimaryCv(candidateId: string): Observable<HttpResponse<Blob>> {
    return this.download(`/api/candidates/${candidateId}/cv`);
  }
}
