import { Injectable, signal } from '@angular/core';

export interface Toast {
  id: number;
  kind: 'success' | 'error' | 'info';
  text: string;
}

export interface ConfirmRequest {
  title: string;
  message: string;
  confirmLabel: string;
  danger: boolean;
  resolve: (ok: boolean) => void;
}

@Injectable({ providedIn: 'root' })
export class UiService {
  readonly toasts = signal<Toast[]>([]);
  readonly confirmRequest = signal<ConfirmRequest | null>(null);
  private nextId = 1;

  toast(text: string, kind: Toast['kind'] = 'success', ms = 4000): void {
    const id = this.nextId++;
    this.toasts.update((list) => [...list, { id, kind, text }]);
    setTimeout(() => this.dismiss(id), ms);
  }

  dismiss(id: number): void {
    this.toasts.update((list) => list.filter((t) => t.id !== id));
  }

  confirm(title: string, message: string, confirmLabel: string, danger = false): Promise<boolean> {
    return new Promise((resolve) =>
      this.confirmRequest.set({ title, message, confirmLabel, danger, resolve }),
    );
  }

  answer(ok: boolean): void {
    const request = this.confirmRequest();
    this.confirmRequest.set(null);
    request?.resolve(ok);
  }
}
