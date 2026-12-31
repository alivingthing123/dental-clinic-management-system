import { useState } from 'react';
import { api, errorMessage } from '../api';
import { Field, Message } from './UI';

export default function PatientRegister({ patient, onPatientAdded, onCancel }) {
  const [form, setForm] = useState({
    name: patient?.name || '',
    age: patient?.age ?? '',
    gender: patient?.gender || 'Male',
    phone: patient?.phone || '',
    address: patient?.address || '',
    hasHypertension: !!patient?.hasHypertension,
    hasDiabetes: !!patient?.hasDiabetes,
    drugAllergies: patient?.drugAllergies || '',
    pastSurgeries: patient?.pastSurgeries || '',
  });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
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
      const payload = { ...form, age: Number(form.age) };
      const { data } = patient
        ? await api.put(`/patients/${patient.id}`, payload)
        : await api.post('/patients/register', payload);
      onPatientAdded?.(data);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }
  return (
    <form onSubmit={submit} className="patient-form">
      <Message error={error} />
      <h3>Patient information</h3>
      <p className="text-muted">Fields marked * are required.</p>
      <div className="form-grid">
        <Field
          label="Full name"
          name="name"
          value={form.name}
          onChange={change}
          maxLength={100}
        />
        <Field
          label="Phone number"
          name="phone"
          value={form.phone}
          onChange={change}
          type="tel"
          maxLength={20}
        />
        <Field
          label="Age"
          name="age"
          value={form.age}
          onChange={change}
          type="number"
          min={0}
          max={120}
        />
        <div className="form-field">
          <label htmlFor="gender">Gender *</label>
          <select
            className="form-select"
            id="gender"
            name="gender"
            value={form.gender}
            onChange={change}
          >
            <option>Male</option>
            <option>Female</option>
          </select>
        </div>
        <div className="form-field full-width">
          <label htmlFor="address">Address</label>
          <textarea
            className="form-control"
            id="address"
            name="address"
            value={form.address}
            onChange={change}
            maxLength={500}
            rows={2}
          />
        </div>
      </div>
      <hr className="my-4" />
      <h3>Medical history</h3>
      <div className="d-flex gap-4 my-3 flex-wrap">
        {[
          ['hasHypertension', 'Hypertension'],
          ['hasDiabetes', 'Diabetes'],
        ].map(([name, label]) => (
          <label className="form-check" key={name}>
            <input
              className="form-check-input"
              type="checkbox"
              name={name}
              checked={form[name]}
              onChange={change}
            />
            {label}
          </label>
        ))}
      </div>
      <div className="form-grid">
        <Field
          label="Drug allergies"
          name="drugAllergies"
          value={form.drugAllergies}
          onChange={change}
          required={false}
          maxLength={2000}
        />
        <Field
          label="Past surgeries"
          name="pastSurgeries"
          value={form.pastSurgeries}
          onChange={change}
          required={false}
          maxLength={2000}
        />
      </div>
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
          {busy ? 'Saving…' : patient ? 'Save patient' : 'Register patient'}
        </button>
      </div>
    </form>
  );
}
