import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ResourceState } from './UI';

export default function PatientList({ patients = [] }) {
  const [search, setSearch] = useState('');
  const query = search.toLowerCase().trim();
  const filtered = patients.filter(
    (p) => p.name.toLowerCase().includes(query) || p.phone.includes(query),
  );
  return (
    <>
      <div className="panel-toolbar">
        <div>
          <h3>Patient directory</h3>
          <small>
            {filtered.length} of {patients.length} patients
          </small>
        </div>
        <label className="search-field">
          <span className="visually-hidden">Search by patient name or phone</span>
          <input
            type="search"
            className="form-control"
            placeholder="Search by name or phone…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </label>
      </div>
      <ResourceState empty={!filtered.length}>
        <div className="table-responsive">
          <table className="table clinic-table">
            <thead>
              <tr>
                <th>Patient</th>
                <th>Phone number</th>
                <th>Age / gender</th>
                <th>Address</th>
                <th>
                  <span className="visually-hidden">Actions</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((p) => (
                <tr key={p.id}>
                  <td>
                    <Link className="patient-name" to={`/patients/${p.id}`}>
                      {p.name}
                    </Link>
                    <small className="d-block text-muted">Patient #{p.id}</small>
                  </td>
                  <td>{p.phone}</td>
                  <td>
                    {p.age} · {p.gender}
                  </td>
                  <td>{p.address || '—'}</td>
                  <td className="text-end">
                    <Link
                      className="btn btn-sm btn-outline-primary"
                      to={`/patients/${p.id}`}
                    >
                      View profile
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResourceState>
    </>
  );
}
