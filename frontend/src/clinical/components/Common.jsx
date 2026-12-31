export function Resource({ resource, children }) {
  if (resource.error) {
    return (
      <div className="alert alert-danger">
        Unable to load data: {resource.error}.{' '}
        <button className="btn btn-sm btn-outline-danger" onClick={resource.reload}>
          Retry
        </button>
      </div>
    );
  }
  if (resource.loading || resource.data === undefined) {
    return (
      <div className="loading-state" role="status">
        <span className="loading-indicator" />
        Loading clinic records…
      </div>
    );
  }
  return children(resource.data);
}

export function Panel({ title, action, children }) {
  return (
    <section className="panel">
      <div className="panel-heading">
        <h2>{title}</h2>
        {action}
      </div>
      {children}
    </section>
  );
}

export function Table({
  columns,
  rows,
  emptyTitle = 'Nothing here yet',
  emptyMessage = 'Records will appear here once they have been added.',
}) {
  return (
    <div className="table-responsive">
      <table className="table clinic-table align-middle mb-0">
        <thead>
          <tr>
            {columns.map((column) => (
              <th key={column.label}>{column.label}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, index) => (
            <tr key={row.id ?? row.appointmentId ?? index}>
              {columns.map((column) => (
                <td key={column.label}>
                  {column.render ? column.render(row) : (row[column.key] ?? '—')}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
      {!rows.length && (
        <div className="empty-state">
          <strong>{emptyTitle}</strong>
          <p>{emptyMessage}</p>
        </div>
      )}
    </div>
  );
}

function statusColor(status) {
  if (/CANCEL|INACTIVE|UNPAID/i.test(status)) {
    return 'red';
  }
  if (/^(COMPLETED|CONFIRMED|ACTIVE|PAID)$/i.test(status)) {
    return 'green';
  }
  return 'yellow';
}

export function Status({ value }) {
  const text = String(value ?? 'Not checked in');
  const color = statusColor(text);
  const label = text
    .replaceAll('_', ' ')
    .toLowerCase()
    .replace(/^./, (letter) => letter.toUpperCase());
  return <span className={`status ${color}`}>{label}</span>;
}

export function Stat({ label, value, icon: Icon, color = 'blue' }) {
  return (
    <div className={`stat ${color}`}>
      <span className="stat-icon">
        <Icon size={19} />
      </span>
      <span>{label}</span>
      <strong>
        {typeof value === 'number' ? value.toLocaleString() : (value ?? '—')}
      </strong>
    </div>
  );
}
