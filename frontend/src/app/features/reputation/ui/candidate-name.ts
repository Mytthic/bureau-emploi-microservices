import { Component, computed, effect, inject, input, untracked } from '@angular/core';
import { Candidates } from '../services/candidates';

/** The name of a candidate from their id: <app-candidate-name [id]="item.candidateId" /> */
@Component({
  selector: 'app-candidate-name',
  template: `{{ text() }}`,
})
export class CandidateName {
  private readonly candidates = inject(Candidates);
  readonly id = input.required<string>();

  protected readonly text = computed(
    () =>
      this.candidates.nameOf(this.id()) ??
      (this.candidates.loading() ? 'Loading...' : 'Name not available'),
  );

  constructor() {
    effect(() => {
      const id = this.id();
      // untracked: runs again only for another id, not each time a name arrives
      untracked(() => this.candidates.load(id));
    });
  }
}
