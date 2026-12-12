import { expect, test } from '@playwright/test';

test.describe('greeting page', () => {
  test('greets the name typed in', async ({ page }) => {
    await page.route('**/greeting?**', (route) => route.fulfill({ json: { message: 'Hello, Ada!' } }));

    await page.goto('/greeting');
    await page.getByLabel('Name').fill('Ada');
    await page.getByRole('button', { name: 'Greet' }).click();

    await expect(page.getByTestId('greeting')).toHaveText('Hello, Ada!');
  });
});
