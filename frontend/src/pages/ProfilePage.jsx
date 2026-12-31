import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api, errorMessage } from '../api';
import { useAuth } from '../auth/AuthContext';
import { PageHeader, Field, Message, Badge } from '../components/UI';

export default function ProfilePage() {
  const { user, setUser, role } = useAuth();
  const [form, setForm] = useState({
    name: user.name,
    email: user.email || '',
    phoneNumber: user.phoneNumber || '',
  });
  const [password, setPassword] = useState({
    currentPassword: '',
    newPassword: '',
  });
  const [busy, setBusy] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const navigate = useNavigate();
  async function save(e) {
    e.preventDefault();
    setBusy('profile');
    setError('');
    setSuccess('');
    try {
      const { data } = await api.put('/auth/me', form);
      setUser(data);
      setSuccess('Your profile has been updated.');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy('');
    }
  }
  async function changePassword(e) {
    e.preventDefault();
    setBusy('password');
    setError('');
    setSuccess('');
    try {
      await api.put('/auth/password', password);
      setUser(null);
      navigate('/login', { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy('');
    }
  }
  return (
    <>
      <PageHeader title="My profile" />
      <Message error={error} success={success} />
      <div className="profile-grid">
        <section className="clinic-panel p-4">
          <div className="panel-title">
            <h3>Personal information</h3>
            <Badge status={role} />
          </div>
          <p className="text-muted">Username: {user.username}</p>
          <form onSubmit={save} className="d-grid gap-3">
            {[
              ['name', 'Full name'],
              ['email', 'Email'],
              ['phoneNumber', 'Phone number'],
            ].map(([name, label]) => (
              <Field
                key={name}
                name={name}
                label={label}
                value={form[name]}
                onChange={(e) => setForm({ ...form, [name]: e.target.value })}
                required={name === 'name'}
                type={
                  name === 'email' ? 'email' : name === 'phoneNumber' ? 'tel' : 'text'
                }
                maxLength={name === 'phoneNumber' ? 20 : 100}
              />
            ))}
            <div>
              <button className="btn btn-primary" disabled={!!busy}>
                {busy === 'profile' ? 'Saving…' : 'Save profile'}
              </button>
            </div>
          </form>
        </section>
        <section className="clinic-panel p-4">
          <form onSubmit={changePassword} className="d-grid gap-3">
            <Field
              label="Current password"
              name="currentPassword"
              type="password"
              value={password.currentPassword}
              onChange={(e) =>
                setPassword({ ...password, currentPassword: e.target.value })
              }
              autoComplete="current-password"
            />
            <Field
              label="New password"
              name="newPassword"
              type="password"
              value={password.newPassword}
              onChange={(e) => setPassword({ ...password, newPassword: e.target.value })}
              minLength={8}
              maxLength={72}
              autoComplete="new-password"
            />
            <div>
              <button className="btn btn-outline-primary" disabled={!!busy}>
                {busy === 'password' ? 'Updating…' : 'Update password'}
              </button>
            </div>
          </form>
        </section>
      </div>
    </>
  );
}
