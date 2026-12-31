import { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import useResource from '../hooks/useResource';
import { api, errorMessage } from '../api';
import { Field, Message } from '../components/UI';
import Icon from '../components/Icon';

export default function AuthPage() {
  const auth = useAuth();
  const status = useResource('/auth/status');
  const [mode, setMode] = useState('login');
  const [values, setValues] = useState({
    username: '',
    password: '',
    name: '',
    email: '',
    phoneNumber: '',
  });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [busy, setBusy] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const setup = status.data?.setupRequired;
  const register = mode === 'register' || setup;
  const from = location.state?.from;
  const destination =
    typeof from === 'string' &&
    from.startsWith('/') &&
    !from.startsWith('//') &&
    from !== '/login'
      ? from
      : '/overview';
  if (auth.user) return <Navigate to={destination} replace />;
  const change = (e) => setValues({ ...values, [e.target.name]: e.target.value });
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    setSuccess('');
    try {
      if (register && !setup) {
        const { data } = await api.post('/auth/register', values);
        setSuccess(data.message);
        setMode('login');
        setValues({ ...values, password: '' });
      } else {
        await auth.login(
          register ? values : { username: values.username, password: values.password },
          setup,
        );
        navigate(destination, { replace: true });
      }
    } catch (err) {
      setError(errorMessage(err));
      status.refresh();
    } finally {
      setBusy(false);
    }
  }
  return (
    <main className="auth-shell" id="main-content">
      <section className="auth-intro d-flex flex-column justify-content-start gap-4">
        <a className="clinic-brand" href="/login">
          <span className="brand-mark">S.</span>
          <span>
            <strong>Dental Clinic Management</strong>
          </span>
        </a>
        <div>
          <div className="eyebrow">A BETTER DAY AT YOUR CLINIC</div>
          <h1>
            More time for
            <br />
            patient care.
          </h1>
          <p>
            One shared workspace for patients, appointments, consultations, and billing.
          </p>
          <div className="auth-features">
            <span>
              <Icon name="people" /> Patient records, together
            </span>
            <span>
              <Icon name="calendar" /> An organized daily schedule
            </span>
            <span>
              <Icon name="shield" /> The right access for every role
            </span>
          </div>
        </div>
        <small>Dental Clinic · Patients, clinical records & billing</small>
      </section>
      <section className="auth-panel ">
        <div className="auth-card">
          <span className="eyebrow">WELCOME TO YOUR WORKSPACE</span>
          <h2>
            {setup
              ? 'Set up your clinic'
              : register
                ? 'Request an account'
                : 'Welcome back'}
          </h2>
          <p className="text-muted">
            {setup
              ? 'Create your first administrator. You can add doctors and receptionists after signing in.'
              : register
                ? 'New accounts need administrator approval before signing in.'
                : 'Sign in to manage your clinic day.'}
          </p>
          <Message error={error || status.error} success={success} />
          {status.error && (
            <button className="btn btn-outline-primary mb-3" onClick={status.refresh}>
              Retry connection
            </button>
          )}
          <form onSubmit={submit} className="d-grid gap-3 ">
            {register && (
              <Field
                label="Full name"
                name="name"
                value={values.name}
                onChange={change}
                maxLength={100}
                autoComplete="name"
              />
            )}
            <Field
              label="Username"
              name="username"
              value={values.username}
              onChange={change}
              autoComplete="username"
              minLength={register ? 3 : undefined}
              maxLength={50}
              pattern={register ? '[a-zA-Z0-9._-]+' : undefined}
            />
            <Field
              label="Password"
              name="password"
              value={values.password}
              onChange={change}
              type="password"
              placeholder={register ? 'Use at least 8 characters for your password' : undefined}
              minLength={register ? 8 : undefined}
              maxLength={72}
              autoComplete={register ? 'new-password' : 'current-password'}
            />
            {register && (
              <>
                <Field
                  label="Email"
                  name="email"
                  value={values.email}
                  onChange={change}
                  type="email"
                  required={false}
                  maxLength={100}
                  autoComplete="email"
                />
                <Field
                  label="Phone number"
                  name="phoneNumber"
                  value={values.phoneNumber}
                  onChange={change}
                  type="tel"
                  required={false}
                  maxLength={20}
                />
              </>
            )}
            <button
              className="btn btn-primary py-3"
              disabled={busy || status.loading || !!status.error || auth.loading}
            >
              {busy
                ? 'Please wait…'
                : setup
                  ? 'Create administrator'
                  : register
                    ? 'Request account'
                    : 'Sign in'}
            </button>
          </form>
          {!setup && (
            <div className="auth-switch">
              {register ? 'Already have an account?' : 'New to the clinic?'}{' '}
              <button
                className="btn btn-link"
                onClick={() => {
                  setMode(register ? 'login' : 'register');
                  setError('');
                  setSuccess('');
                }}
              >
                {register ? 'Sign in' : 'Request access'}
              </button>
            </div>
          )}
          <div className="auth-note">
            <Icon name="shield" size={18} /> Secure access for administrators, doctors,
            and receptionists.
          </div>
        </div>
      </section>
    </main>
  );
}
