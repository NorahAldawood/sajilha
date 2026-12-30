import { DOCUMENT } from '@angular/common';
import { Injectable, computed, inject, signal } from '@angular/core';
import { ar } from './ar';
import { en, TranslationKey } from './en';

export type Lang = 'ar' | 'en';
const STORAGE_KEY = 'sajjilha.lang';
const DICTIONARIES: Record<Lang, Record<TranslationKey, string>> = { ar, en };

@Injectable({ providedIn: 'root' })
export class I18nService {
  private readonly document = inject(DOCUMENT);
  readonly lang = signal<Lang>(this.initialLang());
  readonly dir = computed(() => (this.lang() === 'ar' ? 'rtl' : 'ltr'));

  constructor() {
    this.apply();
  }

  t(key: TranslationKey, params?: Record<string, string | number>): string {
    let text: string = DICTIONARIES[this.lang()][key] ?? key;
    if (params) {
      for (const [name, value] of Object.entries(params)) {
        text = text.replaceAll(`{${name}}`, String(value));
      }
    }
    return text;
  }

  toggle(): void {
    this.set(this.lang() === 'ar' ? 'en' : 'ar');
  }

  set(lang: Lang): void {
    this.lang.set(lang);
    try {
      localStorage.setItem(STORAGE_KEY, lang);
    } catch {}
    this.apply();
  }

  private apply(): void {
    const html = this.document.documentElement;
    html.lang = this.lang();
    html.dir = this.dir();
    this.document.title = this.t('app.name');
  }

  private initialLang(): Lang {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      if (saved === 'ar' || saved === 'en') {
        return saved;
      }
    } catch {
      // ignore
    }
    return 'en';
  }
}
