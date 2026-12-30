import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TPipe } from '../../core/i18n/t.pipe';

@Component({
  selector: 'app-not-found',
  imports: [TPipe, RouterLink],
  template: `
    <div class="card" style="text-align:center; max-width: 30rem; margin-inline: auto">
      <h1>{{ 'notFound.title' | t }}</h1>
      <a class="btn primary" routerLink="/">{{ 'notFound.back' | t }}</a>
    </div>
  `,
})
export class NotFoundComponent {}
