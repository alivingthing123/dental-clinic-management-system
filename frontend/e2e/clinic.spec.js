import { test, expect } from '@playwright/test';

test('combined booking, consultation, prescription and invoice workflow', async ({
  page,
}) => {
  await page.setViewportSize({ width: 1600, height: 1000 });
  const errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  await page.goto('/patients');
  await expect(page).toHaveURL(/\/login/);
  await expect(page.getByRole('heading', { name: 'Set up your clinic' })).toBeVisible();
  await page.getByLabel('Full name').fill('Han Thae Admin');
  await page.getByLabel('Username').fill('clinicadmin');
  await page.locator('#password').fill('ClinicAdmin123!');
  await page.getByRole('button', { name: 'Create administrator' }).click();
  await expect(
    page.getByRole('heading', { name: 'Patients', exact: true }),
  ).toBeVisible();
  await page.getByRole('link', { name: 'Overview', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Clinic overview' })).toBeVisible();
  await expect(page.getByText('Loading clinic records…')).toHaveCount(0);
  await page.screenshot({
    path: 'test-results/overview-desktop-empty.png',
    animations: 'disabled',
  });

  await page.getByRole('link', { name: 'Team & access', exact: true }).click();
  async function addStaff(name, username, role) {
    await page.getByRole('button', { name: 'Add staff member' }).click();
    await page.getByLabel('Full name').fill(name);
    await page.getByLabel('Username').fill(username);
    await page.getByLabel('Initial password').fill('StaffPass123!');
    await page.getByLabel('Role', { exact: false }).selectOption(role);
    await page.getByRole('button', { name: 'Create account', exact: true }).click();
    await expect(page.getByText('Staff account created.', { exact: true })).toBeVisible();
    await expect(page.getByRole('cell', { name, exact: true })).toBeVisible();
  }
  await addStaff('Dr. Han', 'drhan', 'DOCTOR');
  await addStaff('Amy Reception', 'amy', 'RECEPTIONIST');
  await page.getByRole('link', { name: 'Treatments', exact: true }).click();
  await page.getByLabel('Treatment name', { exact: true }).fill('Filling');
  await page.getByLabel('Price (MMK)', { exact: true }).fill('50000');
  await page.getByRole('button', { name: 'Save Treatment', exact: true }).click();
  await expect(page.getByText('Treatment saved.', { exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'Medicines', exact: true }).click();
  await page.getByLabel('Medicine name', { exact: true }).fill('Medicine A');
  await page.getByLabel('Selling price (MMK)', { exact: true }).fill('1500');
  await page.getByRole('button', { name: 'Save Medicine', exact: true }).click();
  await expect(page.getByText('Medicine saved.', { exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'Patients', exact: true }).click();
  await page.getByRole('link', { name: 'Register patient', exact: true }).click();
  await page.getByLabel('Full name').fill('Mya Mya');
  await page.getByLabel('Phone number').fill('0991234567');
  await page.locator('#age').fill('28');
  await page.getByLabel('Gender').selectOption('Female');
  await page.getByLabel('Address').fill('Yangon');
  await page.getByLabel('Diabetes', { exact: true }).check();
  await page.getByLabel('Drug allergies').fill('Penicillin');
  await page.getByRole('button', { name: 'Register patient', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Mya Mya' })).toBeVisible();
  await expect(page.getByText('Penicillin', { exact: false })).toBeVisible();
  await page.getByRole('link', { name: 'Book appointment', exact: true }).click();
  await page.getByLabel('Doctor', { exact: true }).selectOption({ label: 'Dr. Han' });
  const start = new Date(Date.now() + 10 * 60 * 1000);
  const end = new Date(Date.now() + 40 * 60 * 1000);
  const hhmm = (d) =>
    `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  await page.getByLabel('Start time').fill(hhmm(start));
  await page.getByLabel('End time').fill(hhmm(end));
  await page.getByLabel('Reason for visit').fill('Dental checkup');
  await page.getByRole('button', { name: 'Book appointment', exact: true }).click();
  await expect(page.getByText('Appointment booked successfully.')).toBeVisible();
  await page.getByRole('button', { name: 'Confirm', exact: true }).click();
  await expect(page.getByText('Appointment confirmed.', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Check in', exact: true }).click();
  await expect(page.getByText('Patient checked in. Queue number #1.')).toBeVisible();
  await page.getByRole('link', { name: 'Patient queue', exact: true }).click();
  await page.getByRole('button', { name: 'Skip', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Recall', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Recall', exact: true }).click();
  await expect(
    page.getByRole('button', { name: 'Start consultation', exact: true }),
  ).toBeVisible();
  await page.getByRole('link', { name: 'Overview', exact: true }).click();
  await expect(page.getByText('Loading clinic records…')).toHaveCount(0);
  await page.screenshot({
    path: 'test-results/overview-desktop.png',
    animations: 'disabled',
  });

  async function signIn(username, password = 'StaffPass123!') {
    await page.getByLabel('Username').fill(username);
    await page.locator('#password').fill(password);
    await page.getByRole('button', { name: 'Sign in', exact: true }).click();
    await expect(
      page.getByRole('button', { name: 'Sign out', exact: true }),
    ).toBeVisible();
    await page.goto('/overview');
    await expect(page.getByRole('heading', { name: 'Clinic overview' })).toBeVisible();
  }
  await page.getByRole('button', { name: 'Sign out', exact: true }).click();
  await signIn('drhan');
  await expect(
    page.getByRole('link', { name: 'Team & access', exact: true }),
  ).toHaveCount(0);
  await expect(
    page.getByRole('link', { name: 'Book an appointment', exact: true }),
  ).toHaveCount(0);
  await page.getByRole('link', { name: 'Patient queue', exact: true }).click();
  await page.getByRole('button', { name: 'Start consultation', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Complete', exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'Write clinical notes', exact: true }).click();
  await page.getByLabel('Diagnosis *', { exact: true }).fill('Tooth decay');
  await page.getByRole('checkbox', { name: /Filling/ }).check();
  await page.getByRole('button', { name: '+ Add medicine', exact: true }).click();
  await page.locator('#medicine-0').selectOption({ label: 'Medicine A' });
  await page.locator('#medicine-0-dosage').fill('One tablet');
  await page.locator('#medicine-0-frequency').fill('Twice daily');
  await page.locator('#medicine-0-duration').fill('Three days');
  await page.getByLabel('Clinical notes', { exact: true }).fill('Review in one week.');
  await page.getByRole('button', { name: 'Save Consultation', exact: true }).click();
  await expect(page).toHaveURL(/\/medical-records\/\d+$/);
  await expect(page.getByText('Tooth decay', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Prescriptions', exact: true }).click();
  await expect(page.getByRole('cell', { name: 'Medicine A', exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'Medical records', exact: true }).click();
  await page.getByRole('link', { name: 'View record', exact: true }).click();
  await expect(page.getByText('Tooth decay', { exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'Patient queue', exact: true }).click();
  await expect(
    page.getByRole('link', { name: 'View record', exact: true }),
  ).toBeVisible();
  await page.getByRole('button', { name: 'Complete', exact: true }).click();
  await expect(
    page.locator('tbody').getByText('COMPLETED', { exact: true }),
  ).toBeVisible();
  await page.getByRole('link', { name: 'My profile', exact: true }).click();
  await page.getByLabel('Full name').fill('Dr. Han Thae');
  await page.getByRole('button', { name: 'Save profile', exact: true }).click();
  await expect(page.getByText('Your profile has been updated.')).toBeVisible();
  await page.getByLabel('Current password').fill('StaffPass123!');
  await page.locator('#newPassword').fill('UpdatedDoctor123!');
  await page.getByRole('button', { name: 'Update password', exact: true }).click();
  await expect(page).toHaveURL(/\/login/);
  await signIn('drhan', 'UpdatedDoctor123!');
  await page.getByRole('button', { name: 'Sign out', exact: true }).click();
  await signIn('amy');
  await page.goto('/staff');
  await expect(page).toHaveURL(/\/overview/);
  await page.getByRole('link', { name: 'Patients', exact: true }).click();
  await page
    .getByRole('searchbox', { name: 'Search by patient name or phone' })
    .fill('099123');
  await expect(page.getByRole('link', { name: 'Mya Mya', exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'Appointments', exact: true }).click();
  await expect(
    page.locator('tbody').getByText('COMPLETED', { exact: true }),
  ).toBeVisible();
  await expect(page.getByRole('button', { name: 'Complete', exact: true })).toHaveCount(
    0,
  );
  await page.getByRole('button', { name: 'Sign out', exact: true }).click();

  await page.getByRole('button', { name: 'Request access', exact: true }).click();
  await page.getByLabel('Full name').fill('New Receptionist');
  await page.getByLabel('Username').fill('newstaff');
  await page.locator('#password').fill('NewStaff123!');
  await page.getByRole('button', { name: 'Request account', exact: true }).click();
  await expect(page.getByText(/An administrator must activate/)).toBeVisible();
  await signIn('clinicadmin', 'ClinicAdmin123!');
  await page.getByRole('link', { name: 'Team & access', exact: true }).click();
  await page
    .getByRole('row')
    .filter({ hasText: 'New Receptionist' })
    .getByRole('button', { name: 'Review / activate' })
    .click();
  await page.getByLabel(/Active account/).check();
  await page.getByRole('button', { name: 'Save changes', exact: true }).click();
  await expect(page.getByText('Staff account updated.')).toBeVisible();

  await page.getByRole('link', { name: 'Invoices', exact: true }).click();
  await page.getByLabel('Patient name *', { exact: true }).selectOption({ index: 1 });
  await page
    .getByLabel('Linked medical record', { exact: true })
    .selectOption({ index: 1 });
  await page
    .getByLabel('Choose catalog item 1', { exact: true })
    .selectOption({ index: 1 });
  await page.getByRole('button', { name: '+ Add item', exact: true }).click();
  await page.getByLabel('Item 2 type', { exact: true }).selectOption('MEDICINE');
  await page
    .getByLabel('Choose catalog item 2', { exact: true })
    .selectOption({ index: 1 });
  await page.getByLabel('Item 2 quantity', { exact: true }).fill('2');
  await page.getByLabel('Payment status', { exact: true }).selectOption('PAID');
  await page.getByRole('button', { name: 'Save invoice', exact: true }).click();
  await expect(page.getByText(/Invoice #\d+ saved/)).toBeVisible();
  await expect(page.getByRole('cell', { name: '53,000', exact: true })).toBeVisible();

  await page.setViewportSize({ width: 390, height: 844 });
  await expect(page.getByRole('button', { name: 'Open navigation' })).toBeVisible();
  await page.getByRole('button', { name: 'Open navigation' }).click();
  await page.getByRole('link', { name: 'Overview', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Clinic overview' })).toBeVisible();
  await expect(page.getByText('Loading clinic records…')).toHaveCount(0);
  await page.screenshot({
    path: 'test-results/overview-mobile.png',
    fullPage: true,
    animations: 'disabled',
  });
  expect(
    await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth),
  ).toBe(true);
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Clinic overview' })).toBeVisible();
  await page.getByRole('button', { name: 'Sign out', exact: true }).click();
  await signIn('newstaff', 'NewStaff123!');
  expect(errors).toEqual([]);
});
