import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/averages/averages-page').then((m) => m.AveragesPage),
  },
  {
    path: 'greeting',
    loadComponent: () => import('./features/greeting/greeting-page').then((m) => m.GreetingPage),
  },
];
