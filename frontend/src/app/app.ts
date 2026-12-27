import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

/** Root component. The layout is in core/layout/shell. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  template: '<router-outlet />',
})
export class App {}
