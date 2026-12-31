import { test, expect } from '@playwright/test';

test('admin confirms account deletion and can recover from a rejected deletion', async ({
  page,
}) => {
  const admin = {
    id: 1,
    name: 'Clinic Admin',
    username: 'admin',
    role: { roleName: 'ADMIN' },
    isActive: true,
  };
  const member = {
    id: 2,
    name: 'Test Doctor',
    username: 'doctor',
    role: { roleName: 'DOCTOR' },
    isActive: true,
  };
  let members = [admin, member];
  let deletionRequests = 0;
  await page.route('**/api/**', async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (path === '/api/auth/me') return route.fulfill({ json: admin });
    if (path === '/api/auth/csrf') {
      return route.fulfill({ json: { token: 'test-csrf-token' } });
    }
    if (path === '/api/staff') return route.fulfill({ json: members });
    if (path === '/api/staff/2' && request.method() === 'DELETE') {
      deletionRequests += 1;
      expect(request.headers()['x-csrf-token']).toBe('test-csrf-token');
      if (deletionRequests === 1) {
        return route.fulfill({
          status: 409,
          json: { message: 'Account cannot be deleted.' },
        });
      }
      members = [admin];
      return route.fulfill({ status: 204 });
    }
    return route.fulfill({ status: 404 });
  });

  await page.goto('/staff');
  const memberRow = page.getByRole('row').filter({ hasText: 'Test Doctor' });
  const deleteButton = page.getByRole('button', {
    name: 'Delete account for doctor',
    exact: true,
  });
  await expect(deleteButton).toBeVisible();
  await expect(
    page.getByRole('button', { name: 'Delete account for admin', exact: true }),
  ).toHaveCount(0);

  page.once('dialog', async (dialog) => {
    expect(dialog.message()).toContain('Test Doctor (doctor)');
    await dialog.dismiss();
  });
  await deleteButton.click();
  expect(deletionRequests).toBe(0);
  await expect(memberRow).toBeVisible();

  page.once('dialog', (dialog) => dialog.accept());
  await deleteButton.click();
  await expect(page.getByRole('alert')).toHaveText('Account cannot be deleted.');
  await expect(deleteButton).toBeEnabled();
  await expect(memberRow).toBeVisible();

  await memberRow.getByRole('button', { name: 'Edit access' }).click();
  await expect(page.getByRole('heading', { name: 'Edit staff account' })).toBeVisible();
  page.once('dialog', (dialog) => dialog.accept());
  await deleteButton.click();
  await expect(page.getByText('Staff account deleted.', { exact: true })).toBeVisible();
  await expect(memberRow).toHaveCount(0);
  await expect(page.getByRole('heading', { name: 'Edit staff account' })).toHaveCount(0);
  await expect(page.getByRole('alert')).toHaveCount(0);
  expect(deletionRequests).toBe(2);
});
