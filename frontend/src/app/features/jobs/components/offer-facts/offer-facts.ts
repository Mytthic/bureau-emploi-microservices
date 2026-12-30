import { DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { JobMatch, JobOffer, contractLabel, salaryText } from '../../models/job.model';

/** Place, contract, salary, deadline and required skills of an offer: the same on every page. */
@Component({
  selector: 'app-offer-facts',
  imports: [DatePipe, MatIconModule],
  template: `
    <div class="facts">
      <span><mat-icon>place</mat-icon>{{ offer().location }}</span>
      <span><mat-icon>badge</mat-icon>{{ contract() }}</span>
      <span><mat-icon>category</mat-icon>{{ offer().categoryName }}</span>
      @if (salary()) {
        <span><mat-icon>payments</mat-icon>{{ salary() }}</span>
      }
      @if (offer().deadline) {
        <span><mat-icon>event</mat-icon>Last day to apply: {{ offer().deadline | date: 'mediumDate' }}</span>
      }
    </div>
    @if (offer().requiredSkills.length) {
      <div class="skills">
        @for (skill of offer().requiredSkills; track skill.id) {
          <span class="skill" [class.skill--mine]="has(skill.skillName)">
            @if (has(skill.skillName)) {
              <mat-icon>check</mat-icon>
            }
            {{ skill.skillName }}
          </span>
        }
      </div>
    }
    @if (match(); as m) {
      <p class="match">You match {{ m.matched.length }} of {{ m.matched.length + m.missing.length }} skills</p>
    }
  `,
  styles: `
    .facts,
    .skills {
      display: flex;
      flex-wrap: wrap;
      gap: 8px 16px;
    }
    .facts span,
    .skill {
      display: inline-flex;
      align-items: center;
      gap: 4px;
    }
    .facts {
      color: var(--mat-sys-on-surface-variant);
      font: var(--mat-sys-body-medium);
    }
    mat-icon {
      width: 18px;
      height: 18px;
      font-size: 18px;
    }
    .skills {
      gap: 8px;
      margin-top: 12px;
    }
    .skill {
      padding: 4px 10px;
      border-radius: 999px;
      background: var(--mat-sys-surface-container-high);
      font: var(--mat-sys-label-medium);
    }
    .skill--mine {
      background: var(--app-success-container);
      color: var(--app-on-success-container);
    }
    .match {
      margin: 8px 0 0;
      font: var(--mat-sys-label-large);
    }
  `,
})
export class OfferFacts {
  readonly offer = input.required<JobOffer>();
  /** Only for a candidate who has a dossier. */
  readonly match = input<JobMatch>();

  protected readonly contract = computed(() => contractLabel(this.offer().contractType));
  protected readonly salary = computed(() => salaryText(this.offer()));

  protected has(skill: string): boolean {
    return this.match()?.matched.includes(skill) ?? false;
  }
}
