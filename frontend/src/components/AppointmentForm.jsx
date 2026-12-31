import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, errorMessage, localDate } from '../api';
import useResource from '../hooks/useResource';
import { Field, Message, ResourceState, MedicalHistory } from './UI';

export default function AppointmentForm({ onAppointmentCreated }) {
  const [params] = useSearchParams();
  const patients = useResource('/patients');
  const doctors = useResource('/staff/doctors');
  const [form, setForm] = useState({
    patientId: params.get('patientId') || '',
    doctorId: '',
    appointmentDate: localDate(),
    appointmentTime: '',
    endTime: '',
    reason: '',
  });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });
  const patient = patients.data?.find((p) => String(p.id) === form.patientId);
  async function submit(e) {
    e.preventDefault();
    setError('');
    if (form.endTime && form.endTime <= form.appointmentTime) {
      setError('End time must be later than start time.');
      return;
    }
    setBusy(true);
    try {
      const { data } = await api.post('/appointments', {
        patient: { id: Number(form.patientId) },
        doctor: form.doctorId ? { id: Number(form.doctorId) } : null,
        appointmentDate: form.appointmentDate,
        appointmentTime: `${form.appointmentTime}:00`,
        endTime: form.endTime ? `${form.endTime}:00` : null,
        reason: form.reason,
      });
      onAppointmentCreated?.(data);
    } catch (err) {
    //   } catch (err) {
    //   const msg = errorMessage(err);
    //   const isOverlap = msg.toLowerCase().includes('overlapping');
    //   setError(
    //     isOverlap
    //       ? `${msg} You can book the next appointment after 2 hours.`
    //       : msg,
    //   );
    // } finally {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }
  return (
    <ResourceState
      loading={patients.loading || doctors.loading}
      error={patients.error || doctors.error}
      refresh={() => {
        patients.refresh();
        doctors.refresh();
      }}
    >
      <form onSubmit={submit}>
        <Message error={error} />
        <h3>Appointment details</h3>
        <p className="text-muted">
          Fields marked * are required. Appointments without an end time reserve 30
          minutes.
        </p>
        <div className="form-grid">
          <div className="form-field">
            <label htmlFor="patientId">Patient *</label>
            <select
              id="patientId"
              name="patientId"
              className="form-select"
              required
              value={form.patientId}
              onChange={change}
            >
              <option value="">Select a patient</option>
              {patients.data?.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name} · {p.phone}
                </option>
              ))}
            </select>
            <Link className="small d-inline-block mt-2" to="/patients/register">
              Register a new patient
            </Link>
          </div>
          <div className="form-field">
            <label htmlFor="doctorId">Doctor</label>
            <select
              id="doctorId"
              name="doctorId"
              className="form-select"
              value={form.doctorId}
              onChange={change}
            >
              <option value="">Not assigned</option>
              {doctors.data?.map((d) => (
                <option value={d.id} key={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
            {!doctors.data?.length && (
              <small className="text-muted">
                An administrator can add doctors in Team & access.
              </small>
            )}
          </div>
          <Field
            label="Appointment date"
            name="appointmentDate"
            type="date"
            value={form.appointmentDate}
            min={localDate()}
            onChange={change}
          />
          <Field
            label="Start time"
            name="appointmentTime"
            type="time"
            value={form.appointmentTime}
            onChange={change}
          />
          <Field
            label="End time"
            name="endTime"
            type="time"
            value={form.endTime}
            onChange={change}
            required={false}
          />
          <div className="form-field full-width">
            <label htmlFor="reason">Reason for visit</label>
            <textarea
              id="reason"
              name="reason"
              className="form-control"
              value={form.reason}
              onChange={change}
              maxLength={2000}
              rows={3}
            />
          </div>
        </div>
        {patient && (
          <div className="history-preview mt-4">
            <MedicalHistory patient={patient} />
            <Link className="small d-inline-block mt-3" to={`/patients/${patient.id}`}>
              View or edit patient record
            </Link>
          </div>
        )}
        <div className="form-footer">
          <Link className="btn btn-outline-secondary" to="/appointments">
            Cancel
          </Link>
          <button className="btn btn-primary" disabled={busy || !patients.data?.length}>
            {busy ? 'Booking…' : 'Book appointment'}
          </button>
        </div>
      </form>
    </ResourceState>
  );
}
