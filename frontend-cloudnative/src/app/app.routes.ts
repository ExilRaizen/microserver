import { Routes } from '@angular/router';
import { MsalGuard } from '@azure/msal-angular';

import { Inicio } from './pages/inicio/inicio';
import { Catalogo } from './pages/catalogo/catalogo';
import { Pedidos } from './pages/pedidos/pedidos';
import { Soporte } from './pages/soporte/soporte';
import { Analitica } from './pages/analitica/analitica';
import { Sistema } from './pages/sistema/sistema';

// Todas las vistas piden sesión: MsalGuard manda al login de Entra ID si no la hay
export const routes: Routes = [
  { path: '', component: Inicio, canActivate: [MsalGuard], title: 'Inicio · Microservers' },
  { path: 'catalogo', component: Catalogo, canActivate: [MsalGuard], title: 'Catálogo · Microservers' },
  { path: 'pedidos', component: Pedidos, canActivate: [MsalGuard], title: 'Pedidos · Microservers' },
  { path: 'soporte', component: Soporte, canActivate: [MsalGuard], title: 'Soporte · Microservers' },
  { path: 'analitica', component: Analitica, canActivate: [MsalGuard], title: 'Analítica · Microservers' },
  { path: 'sistema', component: Sistema, canActivate: [MsalGuard], title: 'Sistema · Microservers' },
  { path: '**', redirectTo: '' }
];
