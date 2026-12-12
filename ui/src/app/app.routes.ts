import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/greeting/greeting-page').then((m) => m.GreetingPage),
  },
];
