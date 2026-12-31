import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api, errorMessage, localDate } from '../api';
import { useAuth } from '../auth/AuthContext';
import useResource from '../hooks/useResource';
import { PageHeader, ResourceState, Message, Badge } from '../components/UI';

export default function QueuePage() {
  const [date, setDate] = useState(localDate());
  const queue = useResource(`/queue?date=${date}`);
  const { canManage, canTreat, user, role } = useAuth();
  const records = useResource(role === 'DOCTOR' ? '/medical-records' : null);
  const [status, setStatus] = useState('ALL');
  const [busy, setBusy] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const today = date === localDate();
  const entries = queue.data || [];
  const rows = entries.filter((q) => status === 'ALL' || q.status === status);
  async function action(q, name) {
    setBusy(q.id);
    setError('');
    setSuccess('');
    try {
      await api.put(`/queue/${q.id}/${name}`);
      setSuccess(`Queue #${q.queueNumber} updated successfully.`);
      queue.refresh();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(null);
    }
  }
  return (
    <>
      <PageHeader title="Patient queue">
        <Link className="btn btn-outline-primary" to="/appointments">
          View appointments
        </Link>
      </PageHeader>
      <Message error={error} success={success} />
      <div className="stat-grid queue-stats">
        {[
          ['WAITING', 'Waiting', 'blue'],
          ['IN_PROGRESS', 'In consultation', 'teal'],
          ['COMPLETED', 'Completed', 'purple'],
          ['SKIPPED', 'Skipped', 'pink'],
        ].map(([s, label, color]) => (
          <div className={`stat-card ${color}`} key={s}>
            <span>{label}</span>
            <strong>
              {queue.loading ? '—' : entries.filter((q) => q.status === s).length}
            </strong>
          </div>
        ))}
      </div>
      <section className="clinic-panel">
        <div className="panel-toolbar">
          <div>
            <h3>{today ? 'Today’s queue' : 'Queue history'}</h3>
          </div>
          <div className="filter-controls">
            <input
              aria-label="Queue date"
              className="form-control"
              type="date"
              value={date}
              max={localDate()}
              onChange={(e) => {
                if (e.target.value) setDate(e.target.value);
              }}
            />
            <button
              className="btn btn-outline-primary"
              onClick={() => setDate(localDate())}
            >
              Today
            </button>
            <button className="btn btn-outline-secondary" onClick={queue.refresh}>
              Refresh
            </button>
          </div>
        </div>
        <div className="queue-tabs" role="group" aria-label="Queue status">
          {['ALL', 'WAITING', 'IN_PROGRESS', 'COMPLETED', 'SKIPPED'].map((s) => (
            <button
              key={s}
              className={`queue-tab ${status === s ? 'selected' : ''}`}
              onClick={() => setStatus(s)}
            >
              {s === 'ALL' ? 'All patients' : s.replaceAll('_', ' ')}
            </button>
          ))}
        </div>
        <ResourceState {...queue} empty={!rows.length}>
          <div className="table-responsive">
            <table className="table clinic-table">
              <thead>
                <tr>
                  <th>Queue</th>
                  <th>Patient</th>
                  <th>Doctor</th>
                  <th>Arrival</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((q) => {
                  const a = q.appointment;
                  const own = role === 'ADMIN' || a.doctor?.id === user.id;
                  const record = records.data?.find(
                    (item) => item.appointmentId === a.id,
                  );
                  return (
                    <tr key={q.id}>
                      <td>
                        <span className="queue-number">#{q.queueNumber}</span>
                      </td>
                      <td>
                        <Link className="patient-name d-block text-nowrap" to={`/patients/${a.patient.id}`}>
                          {a.patient.name}
                        </Link>
                        <small className="d-block text-muted text-nowrap">{a.patient.phone}</small>
                      </td>
                      <td>{a.doctor?.name || 'Not assigned'}</td>
                      <td className="text-nowrap">
                        {new Date(q.checkedInAt).toLocaleTimeString([], {
                          hour: '2-digit',
                          minute: '2-digit',
                        })}
                      </td>
                      <td>
                        <Badge status={q.status} />
                      </td>
                      <td>
                        <div className="table-actions d-flex align-items-center gap-2 flex-nowrap">
                          {role === 'DOCTOR' && own && (
                            <Link
                              className="btn btn-sm btn-outline-primary"
                              to={`/medical-records/patients/${a.patient.id}`}
                            >
                              Medical history
                            </Link>
                          )}
                          {role === 'DOCTOR' &&
                            own &&
                            !records.loading &&
                            !records.error &&
                            (record ? (
                              <Link
                                className="btn btn-sm btn-primary"
                                to={`/medical-records/${record.id}`}
                              >
                                View record
                              </Link>
                            ) : (
                              today &&
                              a.status === 'CONFIRMED' && (
                                <Link
                                  className="btn btn-sm btn-outline-primary"
                                  to={`/consultations/${a.id}/${a.patient.id}`}
                                >
                                  Write clinical notes
                                </Link>
                              )
                            ))}
                          {today && canTreat && own && q.status === 'WAITING' && (
                            <button
                              className="btn btn-sm btn-primary"
                              disabled={busy === q.id}
                              onClick={() => action(q, 'start')}
                            >
                              Start consultation
                            </button>
                          )}
                          {today && canTreat && own && q.status === 'IN_PROGRESS' && (
                            <button
                              className="btn btn-sm btn-success"
                              disabled={busy === q.id}
                              onClick={() => action(q, 'complete')}
                            >
                              Complete
                            </button>
                          )}
                          {today && canManage && q.status === 'WAITING' && (
                            <button
                              className="btn btn-sm btn-outline-secondary"
                              disabled={busy === q.id}
                              onClick={() => action(q, 'skip')}
                            >
                              Skip
                            </button>
                          )}
                          {today &&
                            canManage &&
                            q.status === 'SKIPPED' &&
                            a.status === 'CONFIRMED' && (
                              <button
                                className="btn btn-sm btn-outline-primary"
                                disabled={busy === q.id}
                                onClick={() => action(q, 'recall')}
                              >
                                Recall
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
      </section>
    </>
  );
}
