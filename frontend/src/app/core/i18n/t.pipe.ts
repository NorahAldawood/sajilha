import { Pipe, PipeTransform, inject } from '@angular/core';
import { I18nService } from './i18n.service';
import { TranslationKey } from './en';

@Pipe({ name: 't', pure: false })
export class TPipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(key: TranslationKey | (string & {}), params?: Record<string, string | number>): string {
    return this.i18n.t(key as TranslationKey, params);
  }
}
