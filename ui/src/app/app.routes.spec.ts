import { routes } from './app.routes';
import { GreetingPage } from './features/greeting/greeting-page';

describe('routes', () => {
  it('loads the greeting page at the root path', async () => {
    const [root] = routes;

    expect(root.path).toBe('');
    expect(await root.loadComponent?.()).toBe(GreetingPage);
  });
});
