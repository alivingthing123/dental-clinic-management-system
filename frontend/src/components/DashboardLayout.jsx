import { useState } from 'react';
import { NavLink, Outlet, Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { errorMessage } from '../api';
import Icon from './Icon';

export default function DashboardLayout() {
  const { user, role, logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const [error, setError] = useState('');
  const [signingOut, setSigningOut] = useState(false);
  const links = [
    ['/overview', 'overview', 'Overview'],
    ['/patients', 'people', 'Patients'],
    ['/appointments', 'calendar', 'Appointments'],
    ['/queue', 'queue', 'Patient queue'],
  ];
  if (role === 'ADMIN') {
    links.push(
      ['/staff', 'shield', 'Team & access'],
      ['/treatments', 'plus', 'Treatments'],
      ['/medicines', 'plus', 'Medicines'],
    );
  }
  if (role === 'ADMIN' || role === 'RECEPTIONIST') {
    links.push(['/invoices', 'calendar', 'Invoices']);
  }
  if (role === 'DOCTOR') {
    links.push(['/medical-records', 'shield', 'Medical records']);
  }
  links.push(['/profile', 'user', 'My profile']);
  async function signOut() {
    setSigningOut(true);
    setError('');
    try {
      await logout();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSigningOut(false);
    }
  }
  return (
    <div className="clinic-shell">
      {menuOpen && (
        <button
          className="sidebar-scrim"
          aria-label="Close navigation"
          onClick={() => setMenuOpen(false)}
        />
      )}
      <aside className={`clinic-sidebar ${menuOpen ? 'is-open' : ''}`}>
        <Link className="clinic-brand" to="/overview" onClick={() => setMenuOpen(false)}>
          <span className="brand-mark">S.</span>
          <span>
            <strong>Dental Clinic Management</strong>
          </span>
        </Link>
        <nav aria-label="Clinic navigation">
          {links.map(([to, icon, label]) => (
            <NavLink
              key={to}
              to={to}
              onClick={() => setMenuOpen(false)}
              className={({ isActive }) => `clinic-nav-link ${isActive ? 'active' : ''}`}
            >
              <Icon name={icon} />
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-footer">
          <Icon name="shield" />
          <div>
            Clinic workspace
            <small>
              {role?.toLowerCase().replace(/^./, (c) => c.toUpperCase())} access
            </small>
          </div>
        </div>
      </aside>
      <div className="clinic-main">
        <header className="clinic-topbar">
          <div className="d-flex align-items-center gap-3">
            <button
              className="mobile-menu btn"
              onClick={() => setMenuOpen(true)}
              aria-label="Open navigation"
            >
              <Icon name="menu" />
            </button>
            <span>Clinic workspace</span>
          </div>
          <div className="topbar-account">
            <time>
              {new Date().toLocaleDateString('en-GB', {
                weekday: 'short',
                day: 'numeric',
                month: 'short',
                year: 'numeric',
              })}
            </time>
            <Link to="/profile" className="account-link">
              <Icon name="user" />
              <span>
                {user.name}
                <small>{role}</small>
              </span>
            </Link>
            <button
              className="btn signout-button"
              aria-label="Sign out"
              title="Sign out"
              disabled={signingOut}
              onClick={signOut}
            >
              <Icon name="logout" />
            </button>
          </div>
        </header>
        <main id="main-content" className="clinic-content">
          {error && (
            <div className="alert alert-danger" role="alert">
              {error}
            </div>
          )}
          <Outlet />
        </main>
      </div>
    </div>
  );
}