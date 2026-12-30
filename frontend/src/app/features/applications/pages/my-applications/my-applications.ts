import { Component, OnInit, computed, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Loader } from '@features/reputation/services/loader';
import { LoadArea } from '@features/reputation/ui';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { Application, canDelete, canEdit, canWithdraw } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';
import { OfferTitle } from '../../components/offer-title/offer-title';
import { MyApplicationActions } from '../../services/my-application-actions';

/**
 * CANDIDAT: /applications/mine
 * My applications: edit or delete (while SUBMITTED or warned), then only withdraw, open the details.
 * A warned application shows the reason given by the administrator.
 */
@Component({
  selector: 'app-my-applications',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTableModule,
    MatTooltipModule,
    PageHeader,
    EmptyState,
    LoadArea,
    StatusBadge,
    OfferTitle,
  ],
  templateUrl: './my-applications.html',
  styleUrl: '../../applications.shared.scss',
})
export class MyApplications implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly titles = inject(OfferTitles);
  private readonly actions = inject(MyApplicationActions);

  protected readonly applications = new Loader<Application[]>([]);
  protected readonly hasWarning = computed(() => this.applications.data().some((a) => a.warned));

  protected readonly columns = ['jobOffer', 'status', 'appliedAt', 'actions'];
  protected readonly canEdit = canEdit;
  protected readonly canDelete = canDelete;
  protected readonly canWithdraw = canWithdraw;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.applications.load(this.api.mine(), (list) => this.titles.load(list.map((a) => a.jobOfferId)));
  }

  edit(application: Application): void {
    this.actions.edit(application).subscribe(() => this.load());
  }

  withdraw(application: Application): void {
    this.actions.withdraw(application).subscribe(() => this.load());
  }

  remove(application: Application): void {
    this.actions.remove(application).subscribe(() => this.load());
  }
}
