import { Injectable, computed, inject, signal } from '@angular/core';
import { MsalService } from '@azure/msal-angular';
import { AccountInfo } from '@azure/msal-browser';

/**
 * Envoltorio de MSAL: sabe si hay sesión y quién es el usuario conectado.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private msal = inject(MsalService);

  private cuenta = signal<AccountInfo | null>(null);

  readonly conectado = computed(() => this.cuenta() !== null);
  readonly nombre = computed(() => this.cuenta()?.name ?? this.cuenta()?.username ?? '');
  readonly email = computed(() => this.cuenta()?.username ?? '');
  readonly iniciales = computed(() =>
    this.nombre()
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((p) => p[0]?.toUpperCase())
      .join('')
  );

  actualizarCuenta(): void {
    const cuentas = this.msal.instance.getAllAccounts();
    const activa = this.msal.instance.getActiveAccount() ?? cuentas[0] ?? null;
    if (activa && !this.msal.instance.getActiveAccount()) {
      this.msal.instance.setActiveAccount(activa);
    }
    this.cuenta.set(activa);
  }

  login(): void {
    this.msal.loginRedirect();
  }

  logout(): void {
    this.msal.logoutRedirect();
  }
}
