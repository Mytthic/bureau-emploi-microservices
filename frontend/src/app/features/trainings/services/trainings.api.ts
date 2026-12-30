import { HttpClient, HttpContext } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { ApiService, ListOrPage, asList } from '@core/api/api.service';
import { SKIP_ERROR_TOAST } from '@core/api/http-error.interceptor';
import { environment } from '@env';
import {
  Certificate,
  Enrollment,
  FinalResult,
  Recommendation,
  SessionRequest,
  Trainer,
  TrainerRequest,
  Training,
  TrainingRequest,
  TrainingSession,
  TrainingStatus,
  Verification,
} from '../models/training.model';

/** All calls to MS4 training-service, in one place. Pages never write URLs themselves. */
@Injectable({ providedIn: 'root' })
export class TrainingsApi {
  private readonly api = inject(ApiService);
  /** Only for what ApiService cannot do: download a PDF, and handle an error in the page. */
  private readonly http = inject(HttpClient);

  // ---------- everyone ----------

  catalogue(): Observable<Training[]> {
    return this.list('/api/trainings');
  }

  training(id: string): Observable<Training> {
    return this.api.get(`/api/trainings/${id}`);
  }

  sessionsOf(trainingId: string): Observable<TrainingSession[]> {
    return this.list(`/api/trainings/${trainingId}/sessions`);
  }

  categories(): Observable<string[]> {
    return this.api.get('/api/trainings/categories');
  }

  // ---------- candidate ----------

  /** Only a help in the catalogue: the page works without it, so no error message is shown. */
  recommended(): Observable<Recommendation[]> {
    return this.http.get<Recommendation[]>(`${environment.apiUrl}/api/trainings/recommended`, {
      context: new HttpContext().set(SKIP_ERROR_TOAST, true),
    });
  }

  enroll(sessionId: string): Observable<Enrollment> {
    return this.api.post(`/api/sessions/${sessionId}/enrollments`);
  }

  myEnrollments(): Observable<Enrollment[]> {
    return this.list('/api/enrollments/me');
  }

  cancelEnrollment(id: string): Observable<Enrollment> {
    return this.api.post(`/api/enrollments/${id}/cancel`);
  }

  // ---------- trainer ----------

  /** 404 = no profile yet. The page handles it, so no error message is shown. */
  myProfile(): Observable<Trainer> {
    return this.http.get<Trainer>(`${environment.apiUrl}/api/trainers/me`, {
      context: new HttpContext().set(SKIP_ERROR_TOAST, true),
    });
  }

  createProfile(body: TrainerRequest): Observable<Trainer> {
    return this.api.post('/api/trainers/me', body);
  }

  updateProfile(body: TrainerRequest): Observable<Trainer> {
    return this.api.put('/api/trainers/me', body);
  }

  myTrainings(): Observable<Training[]> {
    return this.list('/api/trainings/mine');
  }

  createTraining(body: TrainingRequest): Observable<Training> {
    return this.api.post('/api/trainings', body);
  }

  updateTraining(id: string, body: TrainingRequest): Observable<Training> {
    return this.api.put(`/api/trainings/${id}`, body);
  }

  submit(id: string): Observable<Training> {
    return this.api.post(`/api/trainings/${id}/submit`);
  }

  publish(id: string): Observable<Training> {
    return this.api.post(`/api/trainings/${id}/publish`);
  }

  archive(id: string): Observable<Training> {
    return this.api.post(`/api/trainings/${id}/archive`);
  }

  mySessions(): Observable<TrainingSession[]> {
    return this.list('/api/sessions/mine');
  }

  session(id: string): Observable<TrainingSession> {
    return this.api.get(`/api/sessions/${id}`);
  }

  createSession(trainingId: string, body: SessionRequest): Observable<TrainingSession> {
    return this.api.post(`/api/trainings/${trainingId}/sessions`, body);
  }

  updateSession(id: string, body: SessionRequest): Observable<TrainingSession> {
    return this.api.put(`/api/sessions/${id}`, body);
  }

  changeSession(id: string, action: 'start' | 'complete' | 'cancel'): Observable<TrainingSession> {
    return this.api.post(`/api/sessions/${id}/${action}`);
  }

  enrollmentsOf(sessionId: string): Observable<Enrollment[]> {
    return this.list(`/api/sessions/${sessionId}/enrollments`);
  }

  updateProgress(id: string, progressPercentage: number): Observable<Enrollment> {
    return this.api.patch(`/api/enrollments/${id}/progress`, { progressPercentage });
  }

  recordResult(id: string, finalResult: FinalResult): Observable<Enrollment> {
    return this.api.patch(`/api/enrollments/${id}/result`, { finalResult });
  }

  issueCertificate(enrollmentId: string): Observable<Certificate> {
    return this.api.post(`/api/enrollments/${enrollmentId}/certificate`);
  }

  // ---------- admin ----------

  allTrainings(status?: TrainingStatus): Observable<Training[]> {
    return this.api.get<ListOrPage<Training>>('/api/trainings/all', { status }).pipe(map(asList));
  }

  approve(id: string): Observable<Training> {
    return this.api.post(`/api/trainings/${id}/approve`);
  }

  reject(id: string, reason: string): Observable<Training> {
    return this.api.post(`/api/trainings/${id}/reject`, { reason });
  }

  trainers(): Observable<Trainer[]> {
    return this.list('/api/trainers');
  }

  setTrainerActive(id: string, active: boolean): Observable<Trainer> {
    return this.api.patch(`/api/trainers/${id}/active`, { active });
  }

  // ---------- certificates ----------

  /** The page shows its own message, so no error message at the bottom of the screen. */
  verify(code: string): Observable<Verification> {
    return this.http.get<Verification>(
      `${environment.apiUrl}/api/certificates/verify/${encodeURIComponent(code)}`,
      { context: new HttpContext().set(SKIP_ERROR_TOAST, true) },
    );
  }

  /** Downloads the PDF with the token (a simple link would not send it), then saves it. */
  downloadCertificate(id: string, trainingTitle: string): Observable<void> {
    return this.http
      .get(`${environment.apiUrl}/api/certificates/${id}/download`, { responseType: 'blob' })
      .pipe(
        map((pdf) => {
          const url = URL.createObjectURL(pdf);
          const link = document.createElement('a');
          link.href = url;
          link.download = `Certificate - ${trainingTitle}.pdf`;
          link.click();
          setTimeout(() => URL.revokeObjectURL(url), 1000);
        }),
      );
  }

  private list<T>(path: string): Observable<T[]> {
    return this.api.get<ListOrPage<T>>(path).pipe(map(asList));
  }
}
