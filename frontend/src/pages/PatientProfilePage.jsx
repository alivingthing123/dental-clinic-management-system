import { useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { api, errorMessage } from '../api';
import { useAuth } from '../auth/AuthContext';
import useResource from '../hooks/useResource';
import PatientRegister from '../components/PatientRegister';
import {
  PageHeader,
  ResourceState,
  MedicalHistory,
  Badge,
  Message,
} from '../components/UI';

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

export default function PatientProfilePage() {
  const { id } = useParams();
  return <PatientProfile key={id} id={id} />;
}
function PatientProfile({ id }) {
  const resource = useResource(`/patients/${id}`);
  const history = useResource(`/appointments/patient/${id}`);
  const { role, canManage } = useAuth();
  const [editing, setEditing] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const location = useLocation();
  const [success, setSuccess] = useState(location.state?.message || '');
  const navigate = useNavigate();
  const patient = resource.data;
  async function remove() {
    if (
      !window.confirm(
        'Delete this patient? Patients with appointment history cannot be deleted.',
      )
    )
      return;
    setBusy(true);
    setError('');
    try {
      await api.delete(`/patients/${id}`);
      navigate('/patients');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      <PageHeader eyebrow="PATIENT RECORD" title={patient?.name || 'Patient profile'}>
        {role === 'DOCTOR' && (
          <Link
            className="btn btn-outline-primary"
            to={`/medical-records/patients/${id}`}
          >
            Medical records
          </Link>
        )}
        <Link className="btn btn-outline-primary" to="/patients">
          All patients
        </Link>
        {canManage && (
          <Link className="btn btn-primary" to={`/appointments/new?patientId=${id}`}>
            Book appointment
          </Link>
        )}
      </PageHeader>
      <Message error={error} success={success} />
      <ResourceState {...resource}>
        {patient && (
          <>
            {editing ? (
              <section className="clinic-panel form-panel">
                <PatientRegister
                  patient={patient}
                  onCancel={() => setEditing(false)}
                  onPatientAdded={() => {
                    setEditing(false);
                    setSuccess('Patient updated successfully.');
                    resource.refresh();
                  }}
                />
              </section>
            ) : (
              <div className="profile-grid">
                <section className="clinic-panel p-4">
                  <div className="panel-title">
                    <h3>Patient information</h3>
                    <button
                      className="btn btn-sm btn-outline-primary"
                      onClick={() => setEditing(true)}
                    >
                      Edit details
                    </button>
                  </div>
                  <dl className="detail-list">
                    <div>
                      <dt>Full name</dt>
                      <dd>{patient.name}</dd>
                    </div>
                    <div>
                      <dt>Phone number</dt>
                      <dd>{patient.phone}</dd>
                    </div>
                    <div>
                      <dt>Age / gender</dt>
                      <dd>
                        {patient.age} · {patient.gender}
                      </dd>
                    </div>
                    <div>
                      <dt>Address</dt>
                      <dd>{patient.address || 'Not recorded'}</dd>
                    </div>
                    <div>
                      <dt>Registered</dt>
                      <dd>
                        {patient.createdAt
                          ? new Date(patient.createdAt).toLocaleDateString()
                          : '—'}
                      </dd>
                    </div>
                  </dl>
                  {role === 'ADMIN' && (
                    <button
                      className="btn btn-sm btn-outline-danger"
                      disabled={busy}
                      onClick={remove}
                    >
                      {busy ? 'Deleting…' : 'Delete patient'}
                    </button>
                  )}
                </section>
                <section className="clinic-panel p-4">
                  <MedicalHistory patient={patient} />
                </section>
              </div>
            )}
            <section className="clinic-panel mt-4">
              <div className="panel-toolbar">
                <h3>Appointment history</h3>
                <span>{history.data?.length || 0} visits</span>
              </div>
              <ResourceState {...history} empty={!history.data?.length}>
                <div className="table-responsive">
                  <table className="table clinic-table">
                    <thead>
                      <tr>
                        <th>Date</th>
                        <th>Time</th>
                        <th>Doctor</th>
                        <th>Reason</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {history.data?.map((a) => (
                        <tr key={a.id}>
                          <td>{a.appointmentDate}</td>
                          <td>{formatTime12Hour(a.appointmentTime)}</td>
                          <td>{a.doctor?.name || 'Not assigned'}</td>
                          <td>{a.reason || '—'}</td>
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
          </>
        )}
      </ResourceState>
    </>
  );
}