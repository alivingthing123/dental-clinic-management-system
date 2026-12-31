import { useState } from 'react';
import { api, errorMessage } from '../api';
import useResource from '../hooks/useResource';
import { PageHeader, ResourceState, Field, Message, Badge } from '../components/UI';
import Icon from '../components/Icon';
import { useAuth } from '../auth/AuthContext';

const empty = {
  name: '',
  username: '',
  password: '',
  email: '',
  phoneNumber: '',
  role: 'RECEPTIONIST',
  isActive: true,
};
function StaffForm({ member, onSaved, onCancel }) {
  const { user, setUser } = useAuth();
  const canResetPassword = member && member.id !== user.id;
  const [form, setForm] = useState(
    member ? { ...member, role: member.role.roleName, password: '' } : { ...empty },
  );
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const change = (e) =>
    setForm({
      ...form,
      [e.target.name]: e.target.type === 'checkbox' ? e.target.checked : e.target.value,
    });
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const { name, username, password, email, phoneNumber, role, isActive } = form;
      if (member) {
        const { data } = await api.put(`/staff/${member.id}`, {
          name,
          username,
          email,
          phoneNumber,
          role,
          isActive,
          ...(canResetPassword && password ? { newPassword: password } : {}),
        });
        if (member.id === user.id) setUser(data);
      } else {
        await api.post('/staff', {
          role,
          account: { name, username, password, email, phoneNumber },
        });
      }
      onSaved();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }
  return (
    <section className="clinic-panel form-panel mb-4">
      <h2>{member ? 'Edit staff account' : 'Create staff account'}</h2>
      <p className="text-muted">
        {member
          ? canResetPassword
            ? 'Leave the new password blank to keep the current password. Use 8–72 characters to set a new password.'
            : 'Change your own password from My profile.'
          : ''}
      </p>
      <Message error={error} />
      <form onSubmit={submit}>
        <div className="form-grid">
          <Field
            label="Full name"
            name="name"
            value={form.name}
            onChange={change}
            maxLength={100}
          />
          <Field
            label="Username"
            name="username"
            value={form.username}
            onChange={change}
            minLength={3}
            maxLength={50}
            pattern="[a-zA-Z0-9._\-]+"
            autoComplete="off"
          />
          {!member && (
            <Field
              label="Initial password"
              name="password"
              type="password"
              value={form.password}
              onChange={change}
              minLength={8}
              maxLength={72}
              autoComplete="new-password"
            />
          )}
          {canResetPassword && (
            <Field
              label="New password"
              name="password"
              type="password"
              value={form.password}
              onChange={change}
              required={false}
              minLength={8}
              maxLength={72}
              pattern=".*\S.*"
              autoComplete="new-password"
            />
          )}
          <Field
            label="Email"
            name="email"
            type="email"
            value={form.email}
            onChange={change}
            required={false}
            maxLength={100}
          />
          <Field
            label="Phone number"
            name="phoneNumber"
            type="tel"
            value={form.phoneNumber}
            onChange={change}
            required={false}
            maxLength={20}
          />
          <div className="form-field">
            <label htmlFor="role">Role *</label>
            <select
              id="role"
              name="role"
              className="form-select"
              value={form.role}
              onChange={change}
            >
              {[ 'DOCTOR', 'RECEPTIONIST'].map((r) => (
                <option key={r}>{r}</option>
              ))}
            </select>
          </div>
        </div>
        {member && (
          <label className="form-check mt-4">
            <input
              className="form-check-input"
              type="checkbox"
              name="isActive"
              checked={form.isActive}
              onChange={change}
            />
            Active account — allow sign in
          </label>
        )}
        <div className="form-footer">
          <button
            type="button"
            className="btn btn-outline-secondary"
            onClick={onCancel}
            disabled={busy}
          >
            Cancel
          </button>
          <button className="btn btn-primary" disabled={busy}>
            {busy ? 'Saving…' : member ? 'Save changes' : 'Create account'}
          </button>
        </div>
      </form>
    </section>
  );
}
export default function StaffPage() {
  const { user } = useAuth();
  const staff = useResource('/staff');
  const [editing, setEditing] = useState(undefined);
  const [success, setSuccess] = useState('');
  const [search, setSearch] = useState('');
  const [error, setError] = useState('');
  const [deleting, setDeleting] = useState(null);
  const rows = (staff.data || []).filter((u) =>
    `${u.name} ${u.username} ${u.role.roleName}`
      .toLowerCase()
      .includes(search.toLowerCase().trim()),
  );
  async function deleteAccount(member) {
    const confirmed = window.confirm(
      `Delete the account for ${member.name} (${member.username})? This cannot be undone.`,
    );
    if (!confirmed) return;

    setDeleting(member.id);
    setError('');
    setSuccess('');
    try {
      await api.delete(`/staff/${member.id}`);
      if (editing?.id === member.id) setEditing(undefined);
      setSuccess('Staff account deleted.');
      staff.refresh();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setDeleting(null);
    }
  }
  return (
    <>
      <PageHeader eyebrow="ADMINISTRATION" title="Team & access">
        <button
          className="btn btn-primary"
          disabled={deleting !== null}
          onClick={() => {
            setEditing(null);
            setSuccess('');
            setError('');
          }}
        >
          <Icon name="plus" size={18} /> Add staff member
        </button>
      </PageHeader>
      <Message error={error} success={success} />
      {editing !== undefined && (
        <StaffForm
          key={editing?.id || 'new'}
          member={editing}
          onCancel={() => setEditing(undefined)}
          onSaved={() => {
            setSuccess(editing ? 'Staff account updated.' : 'Staff account created.');
            setEditing(undefined);
            staff.refresh();
          }}
        />
      )}
      <section className="clinic-panel">
        <div className="panel-toolbar">
          <div>
            <h3>Clinic team</h3>
          </div>
          <input
            className="form-control search-field"
            type="search"
            aria-label="Search staff"
            placeholder="Search your team…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <ResourceState {...staff} empty={!rows.length}>
          <div className="table-responsive">
            <table className="table clinic-table">
              <thead>
                <tr>
                  <th>Team member</th>
                  <th>Username</th>
                  <th>Role</th>
                  <th>Contact</th>
                  <th>Access</th>
                  <th>
                    <span className="visually-hidden">Actions</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {rows.map((u) => (
                  <tr key={u.id}>
                    <td>
                      <strong>{u.name}</strong>
                    </td>
                    <td>{u.username}</td>
                    <td>
                      <Badge status={u.role.roleName} />
                    </td>
                    <td>
                      {u.email || '—'}
                      <small className="d-block text-muted">{u.phoneNumber}</small>
                    </td>
                    <td>
                      <Badge status={u.isActive ? 'ACTIVE' : 'INACTIVE'} />
                    </td>
                    <td className="text-end">
                      <div className="d-flex justify-content-end gap-2">
                        <button
                          className="btn btn-sm btn-outline-primary"
                          disabled={deleting !== null}
                          onClick={() => {
                            setEditing(u);
                            setSuccess('');
                            setError('');
                            window.scrollTo({ top: 0, behavior: 'smooth' });
                          }}
                        >
                          {u.isActive ? 'Edit access' : 'Review / activate'}
                        </button>
                        {u.id !== user.id && (
                          <button
                            type="button"
                            className="btn btn-sm btn-outline-danger"
                            disabled={deleting !== null}
                            onClick={() => deleteAccount(u)}
                            aria-label={`Delete account for ${u.username}`}
                          >
                            {deleting === u.id ? 'Deleting…' : 'Delete'}
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </ResourceState>
      </section>
    </>
  );
}
