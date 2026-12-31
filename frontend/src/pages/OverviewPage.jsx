
import { Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import useResource from '../hooks/useResource';
import { localDate } from '../api';
import { PageHeader, ResourceState, Badge } from '../components/UI';
import Icon from '../components/Icon';

function formatTime(time) {
  if (!time) return '—';

  const [hours, minutes] = time.split(':');
  const hour = Number(hours);
  const period = hour >= 12 ? 'PM' : 'AM';
  const displayHour = hour % 12 || 12;

  return `${displayHour}:${minutes} ${period}`;
}

function TeamTotal() {
  const staff = useResource('/staff');
  return (
    <div className="stat-card pink">
      <div>
        <span>Team members</span>
        <Icon name="user" />
      </div>
      <strong>
        {staff.loading ? '—' : staff.error ? 'Unavailable' : staff.data?.length}
      </strong>
      {staff.error && (
        <button className="btn btn-sm btn-link p-0" onClick={staff.refresh}>
          Retry
        </button>
      )}
    </div>
  );
}

export default function OverviewPage() {
  const patients = useResource('/patients');
  const appointments = useResource('/appointments');
  const queue = useResource('/queue');
  const { role, canManage } = useAuth();
  const today = appointments.data?.filter((a) => a.appointmentDate === localDate()) || [];
  const statuses = ['PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED'];

  return (
    <>
      <PageHeader title="Clinic overview">
        {canManage && (
          <Link className="btn btn-primary" to="/appointments/new">
            Book an appointment
          </Link>
        )}
      </PageHeader>
      <div className="section-label"></div>
      <div className="stat-grid">
        <div className="stat-card blue">
          <div>
            <span>Registered patients</span>
            <Icon name="people" />
          </div>
          <strong>
            {patients.loading
              ? '—'
              : patients.error
                ? 'Unavailable'
                : patients.data?.length}
          </strong>
        </div>
        <div className="stat-card teal">
          <div>
            <span>Appointments</span>
            <Icon name="calendar" />
          </div>
          <strong>
            {appointments.loading
              ? '—'
              : appointments.error
                ? 'Unavailable'
                : appointments.data?.length}
          </strong>
        </div>
        <div className="stat-card purple">
          <div>
            <span>Patients waiting</span>
            <Icon name="queue" />
          </div>
          <strong>
            {queue.loading
              ? '—'
              : queue.error
                ? 'Unavailable'
                : queue.data?.filter((q) => q.status === 'WAITING').length}
          </strong>
        </div>
        {role === 'ADMIN' ? (
          <TeamTotal />
        ) : (
          <div className="stat-card pink">
            <div>
              <span>Today’s appointments</span>
              <Icon name="calendar" />
            </div>
            <strong>
              {appointments.loading
                ? '—'
                : appointments.error
                  ? 'Unavailable'
                  : today.length}
            </strong>
          </div>
        )}
      </div>
      <div className="overview-grid">
        <section className="clinic-panel">
          <div className="panel-toolbar">
            <h3>Appointments</h3>
            <small>By status · all time</small>
          </div>
          <ResourceState {...appointments} empty={!appointments.data?.length}>
            <div className="status-chart">
              {statuses.map((s) => {
                const count =
                  appointments.data?.filter((a) => a.status === s).length || 0;
                return (
                  <div className="chart-row" key={s}>
                    <span>{s.toLowerCase()}</span>
                    <div className="chart-track">
                      <div
                        className={`chart-fill chart-${s.toLowerCase()}`}
                        style={{
                          width: `${(count / (appointments.data?.length || 1)) * 100}%`,
                        }}
                      />
                    </div>
                    <strong>{count}</strong>
                  </div>
                );
              })}
              <Link className="btn btn-outline-primary mt-3" to="/appointments?date=">
                View all appointments
              </Link>
            </div>
          </ResourceState>
        </section>
        <section className="clinic-panel">
          <div className="panel-toolbar">
            <h3>Your waiting room</h3>
            <small>Today</small>
          </div>
          <ResourceState {...queue}>
            <div className="waiting-room">
              <Icon name="queue" size={32} />
              <strong>
                {queue.data?.filter((q) => q.status === 'WAITING').length || 0}
                <small>patients waiting</small>
              </strong>
              <p>
                {queue.data?.filter((q) => q.status === 'IN_PROGRESS').length || 0}{' '}
                consultations in progress
              </p>
              <Link className="btn btn-outline-primary" to="/queue">
                View patient queue
              </Link>
            </div>
          </ResourceState>
        </section>
      </div>
      <section className="clinic-panel mt-4">
        <div className="panel-toolbar">
          <h3>Today’s appointments</h3>
          <Link to="/appointments">View schedule</Link>
        </div>
        <ResourceState {...appointments} empty={!today.length}>
          <div className="table-responsive">
            <table className="table clinic-table">
              <thead>
                <tr>
                  <th>Patient</th>
                  <th>Time</th>
                  <th>Doctor</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {today.slice(0, 6).map((a) => (
                  <tr key={a.id}>
                    <td>
                      <Link className="patient-name" to={`/patients/${a.patient.id}`}>
                        {a.patient.name}
                      </Link>
                    </td>
                    <td>{formatTime(a.appointmentTime)}</td>
                    <td>{a.doctor?.name || 'Not assigned'}</td>
                    <td>
                      <Badge status={a.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </ResourceState>
      </section>
      {patients.error && (
        <div className="alert alert-danger mt-3" role="alert">
          {patients.error}{' '}
          <button className="btn btn-sm btn-outline-danger" onClick={patients.refresh}>
            Retry patients
          </button>
        </div>
      )}
      <section className="clinic-panel mt-4">
        <div className="panel-toolbar">
          <h3>Around the clinic</h3>
        </div>
        <div className="quick-links">
          <Link to="/patients">
            <Icon name="people" />
            <div>
              <strong>Patient directory</strong>
              <small>Find a record and view medical history</small>
            </div>
          </Link>
          <Link to="/appointments">
            <Icon name="calendar" />
            <div>
              <strong>Appointment schedule</strong>
              <small>Plan and manage the clinic day</small>
            </div>
          </Link>
          {role === 'ADMIN' ? (
            <Link to="/staff">
              <Icon name="shield" />
              <div>
                <strong>Your team</strong>
                <small>Manage accounts, roles, and access</small>
              </div>
            </Link>
          ) : (
            <Link to="/profile">
              <Icon name="user" />
              <div>
                <strong>Your profile</strong>
                <small>Keep your information up to date</small>
              </div>
            </Link>
          )}
        </div>
      </section>
    </>
  );
}
