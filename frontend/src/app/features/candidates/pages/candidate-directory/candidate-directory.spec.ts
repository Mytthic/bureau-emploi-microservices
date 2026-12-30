import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { CandidatesApi } from '../../services/candidates.api';
import { CandidateDirectory } from './candidate-directory';

describe('CandidateDirectory', () => {
  const candidate = (firstName: string, city: string, educationLevel: string, skills: string[]) => ({
    id: firstName,
    firstName,
    lastName: 'Test',
    city,
    educationLevel,
    status: 'COMPLETE' as const,
    skills,
  });
  type Page = {
    query: ReturnType<typeof signal<string>>;
    skill: ReturnType<typeof signal<string>>;
    educationFilter: ReturnType<typeof signal<string>>;
    filteredCandidates: () => { firstName: string }[];
  };
  let page: Page;
  const found = () => page.filteredCandidates().map((c) => c.firstName);

  beforeEach(() => {
    const list = [
      candidate('Amal', 'Tunis', 'Master', ['Java', 'SQL']),
      candidate('Badr', 'Tunis', 'Bachelor', ['JavaScript']),
      candidate('Chiraz', 'Sfax', 'Master', ['Java']),
      candidate('Dali', 'Sfax', 'Bachelor', []),
    ];
    TestBed.configureTestingModule({
      imports: [CandidateDirectory],
      providers: [
        provideRouter([]),
        { provide: CandidatesApi, useValue: { listCandidates: () => of(list) } },
      ],
    });
    const fixture = TestBed.createComponent(CandidateDirectory);
    fixture.detectChanges();
    page = fixture.componentInstance as unknown as Page;
  });

  it('finds a skill: Java is not JavaScript, but "jav" finds both', () => {
    expect(found()).toHaveLength(4);
    page.skill.set('java');
    expect(found()).toEqual(['Amal', 'Chiraz']);
    page.skill.set('jav');
    expect(found()).toEqual(['Amal', 'Badr', 'Chiraz']);
  });

  it('combines the skill, the city and the education level', () => {
    page.skill.set('Java');
    page.query.set('tunis');
    expect(found()).toEqual(['Amal']);
    page.educationFilter.set('Bachelor');
    expect(found()).toEqual([]);
  });
});
