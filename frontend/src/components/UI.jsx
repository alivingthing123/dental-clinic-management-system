import Icon from './Icon';

export function PageHeader({
  eyebrow = 'CLINIC WORKSPACE',
  title,
  description,
  children,
}) {
  return (
    <div className="page-heading">
      <div>
        <div className="eyebrow">{eyebrow}</div>
        <h1>{title}</h1>
        <p>{description}</p>
      </div>
      <div className="page-actions">{children}</div>
    </div>
  );
}
export function Message({ error, success }) {
  return (
    <>
      {error && (
        <div className="alert alert-danger" role="alert">
          {error}
        </div>
      )}
      {success && (
        <div className="alert alert-success" role="status">
          {success}
        </div>
      )}
    </>
  );
}
export function ResourceState({ loading, error, refresh, empty = false, children }) {
  if (loading)
    return (
      <div className="empty-state" role="status">
        <span className="spinner-border text-primary" />
        <p>Loading clinic records…</p>
      </div>
    );
  if (error)
    return (
      <div className="empty-state">
        <Message error={error} />
        <button className="btn btn-outline-primary" onClick={refresh}>
          Try again
        </button>
      </div>
    );
  if (empty)
    return (
      <div className="empty-state">
        <Icon name="calendar" size={34} />
        <h3>No records to show</h3>
        <p>Records will appear here as your clinic gets started.</p>
      </div>
    );
  return children;
}
export function Badge({ status }) {
  return (
    <span className={`status-badge status-${status?.toLowerCase()}`}>
      {status?.replaceAll('_', ' ')}
    </span>
  );
}
export function Field({
  label,
  name,
  value,
  onChange,
  type = 'text',
  required = true,
  ...props
}) {
  return (
    <div className="form-field">
      <label htmlFor={name}>
        {label}
        {required && <span aria-hidden="true"> *</span>}
      </label>
      <input
        id={name}
        name={name}
        value={value ?? ''}
        onChange={onChange}
        type={type}
        required={required}
        className="form-control"
        {...props}
      />
    </div>
  );
}
export function MedicalHistory({ patient }) {
  return (
    <div className="medical-summary">
      <h3>Medical history</h3>
      <div className="d-flex flex-wrap gap-2 mb-3">
        <Badge status={patient.hasHypertension ? 'HYPERTENSION' : 'NO_HYPERTENSION'} />
        <Badge status={patient.hasDiabetes ? 'DIABETES' : 'NO_DIABETES'} />
      </div>
      <p>
        <strong>Drug allergies:</strong> {patient.drugAllergies || 'None recorded'}
      </p>
      <p className="mb-0">
        <strong>Past surgeries:</strong> {patient.pastSurgeries || 'None recorded'}
      </p>
    </div>
  );
}
