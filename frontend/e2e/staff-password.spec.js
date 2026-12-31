import { test, expect } from '@playwright/test';

test('admin can edit usernames and optionally reset staff passwords', async ({
  page,
}) => {
  const admin = {
    id: 1,
    name: 'Clinic Admin',
    username: 'admin',
    role: { roleName: 'ADMIN' },
    isActive: true,
  };
  const doctor = {
    id: 2,
    name: 'Test Doctor',
    username: 'doctor',
    role: { roleName: 'DOCTOR' },
    isActive: true,
  };
  const updates = [];

  await page.route('**/api/**', async (route) => {
    const path = new URL(route.request().url()).pathname;
    if (path === '/api/auth/me') return route.fulfill({ json: admin });
    if (path === '/api/auth/csrf') {
      return route.fulfill({ json: { token: 'test-csrf-token' } });
    }
    if (path === '/api/staff') {
      return route.fulfill({ json: [admin, doctor] });
    }
    if (path === '/api/staff/2' && route.request().method() === 'PUT') {
      const update = route.request().postDataJSON();
      updates.push(update);
      if (update.username === 'admin') {
        return route.fulfill({
          status: 409,
          json: { message: 'That username is already in use.' },
        });
      }
      doctor.username = update.username.toLowerCase();
      return route.fulfill({ json: doctor });
    }
    if (path === '/api/staff/1' && route.request().method() === 'PUT') {
      admin.username = route.request().postDataJSON().username.toLowerCase();
      return route.fulfill({ json: admin });
    }
    return route.fulfill({ status: 404, json: { message: 'Not found' } });
  });

  await page.goto('/staff');
  const doctorRow = page.getByRole('row').filter({ hasText: 'Test Doctor' });
  await doctorRow.getByRole('button', { name: 'Edit access' }).click();
  await expect(page.getByLabel('Username')).toHaveValue('doctor');
  await page.getByLabel('Username').fill('a');
  await page.getByRole('button', { name: 'Save changes' }).click();
  expect(updates).toHaveLength(0);
  await page.getByLabel('Username').fill('invalid username');
  await page.getByRole('button', { name: 'Save changes' }).click();
  expect(updates).toHaveLength(0);
  await page.getByLabel('Username').fill('Doctor.Updated');
  await expect(page.getByLabel('New password')).toHaveValue('');
  await page.getByRole('button', { name: 'Save changes' }).click();
  await expect(page.getByText('Staff account updated.', { exact: true })).toBeVisible();
  expect(updates).toHaveLength(1);
  expect(updates[0]).not.toHaveProperty('newPassword');
  expect(updates[0]).not.toHaveProperty('password');
  expect(updates[0].username).toBe('Doctor.Updated');
  await expect(
    doctorRow.getByRole('cell', { name: 'doctor.updated', exact: true }),
  ).toBeVisible();

  await doctorRow.getByRole('button', { name: 'Edit access' }).click();
  await expect(page.getByLabel('Username')).toHaveValue('doctor.updated');
  await page.getByLabel('New password').fill('short');
  await page.getByRole('button', { name: 'Save changes' }).click();
  expect(updates).toHaveLength(1);
  await page.getByLabel('New password').fill('        ');
  await page.getByRole('button', { name: 'Save changes' }).click();
  expect(updates).toHaveLength(1);
  await page.getByLabel('New password').fill('ResetPass123!');
  await page.getByRole('button', { name: 'Save changes' }).click();
  await expect(page.getByText('Staff account updated.', { exact: true })).toBeVisible();
  expect(updates).toHaveLength(2);
  expect(updates[1]).toMatchObject({
    name: 'Test Doctor',
    role: 'DOCTOR',
    isActive: true,
    newPassword: 'ResetPass123!',
  });

  await doctorRow.getByRole('button', { name: 'Edit access' }).click();
  await expect(page.getByLabel('New password')).toHaveValue('');
  await page.getByLabel('Username').fill('admin');
  await page.getByRole('button', { name: 'Save changes' }).click();
  await expect(page.getByRole('alert')).toHaveText('That username is already in use.');
  await expect(page.getByLabel('Username')).toHaveValue('admin');
  await page.getByRole('button', { name: 'Cancel', exact: true }).click();
  await page
    .getByRole('row')
    .filter({ hasText: 'Clinic Admin' })
    .getByRole('button', { name: 'Edit access' })
    .click();
  await expect(page.getByLabel('New password')).toHaveCount(0);
  await expect(page.getByText('Change your own password from My profile.')).toBeVisible();
  await page.getByLabel('Username').fill('admin.updated');
  await page.getByRole('button', { name: 'Save changes' }).click();
  await expect(page.getByText('Staff account updated.', { exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'My profile', exact: true }).click();
  await expect(page.getByText('Username: admin.updated')).toBeVisible();
});
