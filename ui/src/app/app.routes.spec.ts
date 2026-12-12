import { routes } from './app.routes';
import { AveragesPage } from './features/averages/averages-page';
import { GreetingPage } from './features/greeting/greeting-page';

describe('routes', () => {
  it('loads the averages page at the root path', async () => {
    const root = routes.find((route) => route.path === '');

    expect(await root?.loadComponent?.()).toBe(AveragesPage);
  });

  it('loads the greeting page at /greeting', async () => {
    const greeting = routes.find((route) => route.path === 'greeting');

    expect(await greeting?.loadComponent?.()).toBe(GreetingPage);
  });
});
