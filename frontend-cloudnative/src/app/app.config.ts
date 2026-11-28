import { ApplicationConfig, importProvidersFrom, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { HTTP_INTERCEPTORS, provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import {
  MsalModule,
  MsalService,
  MsalGuard,
  MsalBroadcastService,
  MsalInterceptor,
  MSAL_INSTANCE,
  MSAL_GUARD_CONFIG,
  MSAL_INTERCEPTOR_CONFIG,
  MsalGuardConfiguration,
  MsalInterceptorConfiguration
} from '@azure/msal-angular';
import { PublicClientApplication, InteractionType, BrowserCacheLocation, LogLevel } from '@azure/msal-browser';

import { routes } from './app.routes';
import { environment } from '../environments/environment';

function msalInstanceFactory(): PublicClientApplication {
  return new PublicClientApplication({
    auth: environment.msalConfig.auth,
    cache: {
      cacheLocation: BrowserCacheLocation.LocalStorage
    },
    system: {
      loggerOptions: {
        loggerCallback: (level, message) => {
          console.log(message);
        },
        logLevel: environment.production ? LogLevel.Warning : LogLevel.Info,
        piiLoggingEnabled: false
      }
    }
  });
}

function msalGuardConfigFactory(): MsalGuardConfiguration {
  return {
    interactionType: InteractionType.Redirect,
    authRequest: { scopes: [environment.apiConfig.pedidosScope] }
  };
}

function msalInterceptorConfigFactory(): MsalInterceptorConfiguration {
  const { pedidosApiUrl, catalogoApiUrl, soporteApiUrl, pedidosScope, catalogoScope, soporteScope } = environment.apiConfig;

  // MSAL adjunta el token con el scope que corresponde a cada microservicio.
  // Va la ruta exacta y también con /* porque el comodín no cubre la ruta sin segmento extra.
  const protectedResourceMap = new Map<string, Array<string>>();
  protectedResourceMap.set(`${pedidosApiUrl}/api/pedidos`, [pedidosScope]);
  protectedResourceMap.set(`${pedidosApiUrl}/api/pedidos/*`, [pedidosScope]);
  protectedResourceMap.set(`${catalogoApiUrl}/api/catalogo`, [catalogoScope]);
  protectedResourceMap.set(`${catalogoApiUrl}/api/catalogo/*`, [catalogoScope]);
  protectedResourceMap.set(`${soporteApiUrl}/api/soporte`, [soporteScope]);
  protectedResourceMap.set(`${soporteApiUrl}/api/soporte/*`, [soporteScope]);
  // Analítica y administración de Kafka y RabbitMQ (también en Soporte)
  protectedResourceMap.set(`${soporteApiUrl}/api/analitica/*`, [soporteScope]);
  protectedResourceMap.set(`${soporteApiUrl}/api/kafka/*`, [soporteScope]);
  protectedResourceMap.set(`${soporteApiUrl}/api/rabbitmq/*`, [soporteScope]);

  return {
    interactionType: InteractionType.Redirect,
    protectedResourceMap
  };
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptorsFromDi()),
    importProvidersFrom(MsalModule),
    { provide: MSAL_INSTANCE, useFactory: msalInstanceFactory },
    { provide: MSAL_GUARD_CONFIG, useFactory: msalGuardConfigFactory },
    { provide: MSAL_INTERCEPTOR_CONFIG, useFactory: msalInterceptorConfigFactory },
    { provide: HTTP_INTERCEPTORS, useClass: MsalInterceptor, multi: true },
    MsalService,
    MsalGuard,
    MsalBroadcastService
  ]
};
