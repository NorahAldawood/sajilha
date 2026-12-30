import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TPipe } from '../../core/i18n/t.pipe';

@Component({
  selector: 'app-auth-layout',
  imports: [TPipe, RouterLink],
  template: `
    <div class="auth">
      <section class="form-side">
        <div class="inner"><ng-content /></div>
      </section>
      <aside class="brand-side" aria-hidden="true">
        <div class="brand-in">
          <a routerLink="/" tabindex="-1" class="mark">سجلها</a>
          <p class="promise">{{ 'app.tagline' | t }}</p>
          <div class="slip">
            <span>{{ 'reg.crn' | t }}</span>
            <b dir="ltr">30202</b>
          </div>
        </div>
      </aside>
    </div>
  `,
  styles: `
    .auth {
      display: grid;
      grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
      min-height: calc(100vh - 4rem);
      background: var(--surface);
    }
    .form-side {
      display: grid;
      place-items: center;
      padding: 3rem clamp(1.2rem, 5vw, 4rem);
      background: var(--surface);
    }
    .inner {
      width: 100%;
      max-width: 24rem;
    }
    .brand-side {
      background: var(--navy);
      color: #fff;
      display: grid;
      place-items: center;
      padding: 3rem;
      position: relative;
      overflow: hidden;
    }
    .brand-in {
      max-width: 22rem;
    }
    .mark {
      font-family: var(--display);
      font-weight: 700;
      font-size: clamp(3.4rem, 7vw, 5rem);
      line-height: 1.1;
      color: #fff;
      text-decoration: none;
      display: inline-block;
      border-bottom: 5px solid var(--gold);
      padding-bottom: 0.2rem;
    }
    .promise {
      font-family: var(--display);
      font-size: 1.6rem;
      line-height: 1.6;
      color: #d3dae6;
      margin: 1.4rem 0 2.2rem;
    }
    .slip {
      display: inline-block;
      background: var(--gold-bg);
      border: 1px dashed var(--gold);
      border-radius: 4px;
      padding: 0.6rem 1rem;
      transform: rotate(-2deg);
    }
    .slip span {
      display: block;
      font-size: 0.8rem;
      color: var(--gold-ink);
      font-weight: 600;
    }
    .slip b {
      font-size: 2rem;
      letter-spacing: 0.12em;
      color: #5f4210;
    }
    @media (max-width: 860px) {
      .auth {
        grid-template-columns: 1fr;
      }
      .brand-side {
        display: none;
      }
      .form-side {
        padding-top: 2.4rem;
        place-items: start center;
      }
    }
  `,
})
export class AuthLayoutComponent {}
