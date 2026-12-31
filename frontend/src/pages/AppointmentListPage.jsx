import { useState } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { api, errorMessage, localDate } from '../api';
import { useAuth } from '../auth/AuthContext';
import useResource from '../hooks/useResource';
import { PageHeader, ResourceState, Message, Badge } from '../components/UI';
import Icon from '../components/Icon';

function formatTime12Hour(timeStr) {
  if (!timeStr) return '';
  const [rawHour, rawMinute] = String(timeStr).split(':');
  const hour = Number(rawHour);
  if (Number.isNaN(hour)) return timeStr;
  const minute = String(rawMinute ?? '00').padStart(2, '0');
  const period = hour >= 12 ? 'PM' : 'AM';
  const hour12 = hour % 12 === 0 ? 12 : hour % 12;
  return `${hour12}:${minute} ${period}`;
}

export default function AppointmentListPage() {
  const [params, setParams] = useSearchParams();
  const date = params.get('date') ?? localDate();
  const appointments = useResource(`/appointments${date ? `?date=${date}` : ''}`);
  const queue = useResource('/queue');
  const { canManage, canTreat, user, role } = useAuth();
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('ALL');
  const [busy, setBusy] = useState(null);
  const [pendingCancel, setPendingCancel] = useState(null);
  const [error, setError] = useState('');
  const location = useLocation();
  const [success, setSuccess] = useState(location.state?.message || '');

  const rows = (appointments.data || []).filter(
    (a) =>
      (status === 'ALL' || a.status === status) &&
      `${a.patient?.name} ${a.patient?.phone} ${a.doctor?.name || ''} ${a.reason || ''}`
        .toLowerCase()
        .includes(search.trim().toLowerCase()),
  );

  async function executeAction(a, name) {
    setBusy(a.id);
    setError('');
    setSuccess('');
    try {
      if (name === 'check-in') {
        const { data } = await api.post(`/queue/check-in/${a.id}`);
        setSuccess(`Patient checked in. Queue number #${data.queueNumber}.`);
      } else {
        await api.put(`/appointments/${a.id}/${name}`);
        setSuccess(
          `Appointment ${name === 'cancel' ? 'cancelled' : name === 'confirm' ? 'confirmed' : 'completed'}.`,
        );
      }
      appointments.refresh();
      queue.refresh();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(null);
    }
  }

  async function action(a, name) {
    if (name === 'cancel') {
      setPendingCancel(a);
      return;
    }
    await executeAction(a, name);
  }

  return (
    <>
      <PageHeader title="Appointments">
        {canManage && (
          <Link className="btn btn-primary" to="/appointments/new">
            <Icon name="plus" size={18} /> Book appointment
          </Link>
        )}
      </PageHeader>
      <Message error={error} success={success} />
      <section className="clinic-panel">
        <div className="panel-toolbar">
          <div>
            <h3>
              {date === localDate()
                ? 'Today’s schedule'
                : date
                  ? 'Daily schedule'
                  : 'All appointments'}
            </h3>
            <small>{rows.length} appointments</small>
          </div>
          <div className="filter-controls">
            <label>
              <span className="visually-hidden">Appointment date</span>
              <input
                aria-label="Appointment date"
                type="date"
                className="form-control"
                value={date}
                onChange={(e) => setParams({ date: e.target.value })}
              />
            </label>
            <button
              className="btn btn-outline-secondary"
              onClick={() => setParams({ date: '' })}
            >
              All dates
            </button>
            <button
              className="btn btn-outline-primary"
              onClick={() => setParams({ date: localDate() })}
            >
              Today
            </button>
          </div>
        </div>
        <div className="filter-bar">
          <input
            aria-label="Search appointments"
            type="search"
            className="form-control"
            placeholder="Search patient, phone, doctor…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <select
            aria-label="Filter appointment status"
            className="form-select"
            value={status}
            onChange={(e) => setStatus(e.target.value)}
          >
            {['ALL', 'PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED'].map((s) => (
              <option key={s} value={s}>
                {s === 'ALL' ? 'All statuses' : s}
              </option>
            ))}
          </select>
          <button
            className="btn btn-outline-secondary"
            onClick={() => {
              appointments.refresh();
              queue.refresh();
            }}
          >
            Refresh
          </button>
        </div>
        <ResourceState {...appointments} empty={!rows.length}>
          <div className="table-responsive">
            <table className="table clinic-table">
              <thead>
                <tr>
                  <th>Patient</th>
                  <th>Date & time</th>
                  <th>Doctor</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((a) => {
                  const checkedIn = queue.data?.some((q) => q.appointment.id === a.id);
                  const own = role === 'ADMIN' || a.doctor?.id === user.id;
                  return (
                    <tr key={a.id}>
                      <td>
                        <Link className="patient-name" to={`/patients/${a.patient.id}`}>
                          {a.patient.name}
                        </Link>
                        <small className="d-block text-muted">{a.patient.phone}</small>
                      </td>
                      <td className="text-nowrap">
                        {a.appointmentDate}
                        <small className="d-block text-muted">
                          {formatTime12Hour(a.appointmentTime)}
                          {a.endTime ? ` – ${formatTime12Hour(a.endTime)}` : ''}
                        </small>
                      </td>
                      <td>{a.doctor?.name || 'Not assigned'}</td>
                      <td>{a.reason || '—'}</td>
                      <td>
                        <Badge status={a.status} />
                      </td>
                      <td>
                        <div className="table-actions">
                          {canManage && a.status === 'PENDING' && (
                            <button
                              className="btn btn-sm btn-outline-primary"
                              disabled={busy === a.id}
                              onClick={() => action(a, 'confirm')}
                            >
                              Confirm
                            </button>
                          )}
                          {canManage &&
                            a.status === 'CONFIRMED' &&
                            a.appointmentDate === localDate() && (
                              <button
                                className="btn btn-sm btn-primary"
                                disabled={
                                  busy === a.id ||
                                  checkedIn ||
                                  queue.loading ||
                                  !!queue.error
                                }
                                onClick={() => action(a, 'check-in')}
                              >
                                {checkedIn ? 'Checked in' : 'Check in'}
                              </button>
                            )}
                          {canTreat &&
                            own &&
                            a.status === 'CONFIRMED' &&
                            a.appointmentDate === localDate() && (
                              <button
                                className="btn btn-sm btn-outline-success"
                                disabled={busy === a.id}
                                onClick={() => action(a, 'complete')}
                              >
                                Complete
                              </button>
                            )}
                          {canManage && ['PENDING', 'CONFIRMED'].includes(a.status) && (
                            <button
                              className="btn btn-sm btn-outline-danger"
                              disabled={busy === a.id}
                              onClick={() => action(a, 'cancel')}
                            >
                              Cancel
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </ResourceState>
        {queue.error && (
          <div className="p-3">
            <Message error={`Queue status unavailable: ${queue.error}`} />
          </div>
        )}
      </section>

      {pendingCancel && (
        <>
          <div className="modal-backdrop fade show" />
          <div
            className="modal fade show d-block"
            tabIndex="-1"
            role="dialog"
            aria-modal="true"
            aria-labelledby="cancel-appointment-title"
          >
            <div className="modal-dialog modal-dialog-centered">
              <div className="modal-content">
                <div className="modal-header">
                  <h5 className="modal-title" id="cancel-appointment-title">
                    Cancel appointment
                  </h5>
                  <button
                    type="button"
                    className="btn-close"
                    aria-label="Close"
                    disabled={busy === pendingCancel.id}
                    onClick={() => setPendingCancel(null)}
                  />
                </div>
                <div className="modal-body">
                  Cancel <strong>{pendingCancel.patient?.name}</strong>&apos;s appointment?
                </div>
                <div className="modal-footer">
                  <button
                    type="button"
                    className="btn btn-outline-secondary"
                    disabled={busy === pendingCancel.id}
                    onClick={() => setPendingCancel(null)}
                  >
                    Keep appointment
                  </button>
                  <button
                    type="button"
                    className="btn btn-danger"
                    disabled={busy === pendingCancel.id}
                    onClick={async () => {
                      const target = pendingCancel;
                      setPendingCancel(null);
                      await executeAction(target, 'cancel');
                    }}
                  >
                    {busy === pendingCancel.id ? 'Cancelling…' : 'Yes, cancel'}
                  </button>
                </div>
              </div>
            </div>
          </div>
        </>
      )}
    </>
  );
}