/**
 * A job offer as returned by MS2 job-service (GET /api/jobs, GET /api/jobs/{id}).
 * MS2 is not written yet: these are the fields MS3 USES, all optional except id and title,
 * so the page works whatever the exact names chosen by MS2 (companyName or company, location or city).
 * MS2 must use UUID ids (MS3 stores jobOfferId as a UUID).
 */
export interface JobOffer {
  id: string;
  title: string;
  companyName?: string | null;
  company?: string | null;
  location?: string | null;
  city?: string | null;
  contractType?: string | null;
  description?: string | null;
  status?: string | null;
  publishedAt?: string | null;
}

export function jobCompany(job: JobOffer): string {
  return job.companyName || job.company || '';
}

/** Workplace of the offer: also proposed as the place of an on-site interview. */
export function jobLocation(job: JobOffer): string {
  return job.location || job.city || '';
}

/** Only PUBLISHED offers accept applications (offers without a status are shown). */
export function isOpen(job: JobOffer): boolean {
  return !job.status || job.status === 'PUBLISHED';
}
