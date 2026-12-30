import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { CandidatesApi } from '@features/candidates/services/candidates.api';
import { JobOfferRequest } from '../../models/job.model';
import { JobsApi } from '../../services/jobs.api';
import { JobForm } from './job-form';

describe('JobForm', () => {
  const sent: JobOfferRequest[] = [];
  const submitted: string[] = [];

  async function open() {
    sent.length = submitted.length = 0;
    TestBed.configureTestingModule({
      imports: [JobForm],
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        { provide: CandidatesApi, useValue: { listKnownSkills: () => of([{ name: 'Java' }, { name: 'JavaScript' }]) } },
        {
          provide: JobsApi,
          useValue: {
            categories: () => of([{ id: 'c1', name: 'IT', description: null }]),
            createOffer: (request: JobOfferRequest) => (sent.push(request), of({ id: 'o1', status: 'DRAFT' })),
            submitOffer: (id: string) => (submitted.push(id), of({ id, status: 'PENDING' })),
          },
        },
      ],
    });
    const fixture = TestBed.createComponent(JobForm);
    await fixture.whenStable();
    return { fixture, page: fixture.componentInstance as any };
  }

  const good = { title: ' Dev ', location: 'Tunis', contractType: 'CDI', categoryId: 'c1', description: 'Code' };

  it('does not send an empty offer, or a minimum salary greater than the maximum', async () => {
    const { page } = await open();
    page.save(true);
    page.form.patchValue({ ...good, salaryMin: 3000, salaryMax: 1000 });
    page.save(true);
    expect(sent).toEqual([]);
  });

  it('sends the known name of a skill once, even if Enter was forgotten', async () => {
    const { page } = await open();
    page.form.patchValue(good);
    page.addSkill('java');
    page.addSkill('Java');
    page.skill.setValue('Docker');
    page.save(true);
    expect(sent[0].title).toBe('Dev');
    expect(sent[0].deadline).toBeNull();
    expect(sent[0].requiredSkills.map((s) => s.skillName)).toEqual(['Java', 'Docker']);
    expect(submitted).toEqual(['o1']);
  });

  it('keeps a draft as a draft', async () => {
    const { page } = await open();
    page.form.patchValue(good);
    page.save(false);
    expect(sent.length).toBe(1);
    expect(submitted).toEqual([]);
  });
});
