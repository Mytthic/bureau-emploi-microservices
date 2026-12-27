import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Header } from '../header/header';
import { Footer } from '../footer/footer';

/**
 * The frame around every page, like a classic website:
 * header with the menu on top, the page in the middle, the footer at the bottom.
 */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, Header, Footer],
  template: `
    <div class="shell">
      <app-header />
      <main class="page-container">
        <router-outlet />
      </main>
      <app-footer />
    </div>
  `,
  styles: `
    .shell {
      display: flex;
      flex-direction: column;
      min-height: 100vh;
    }
    main {
      flex: 1;
      width: 100%;
      box-sizing: border-box;
    }
  `,
})
export class Shell {}
