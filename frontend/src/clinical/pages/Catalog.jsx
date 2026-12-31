import { useState } from 'react';
import { Panel, Resource, Table } from '../components/Common';
import { useResource } from '../hooks/useResource';
import api from '../services/api';

export default function Catalog({ medicine = false }) {
  const path = medicine ? '/medicines' : '/treatments';
  const nameKey = medicine ? 'medicineName' : 'treatmentName';
  const label = medicine ? 'Medicine' : 'Treatment';
  const resource = useResource(path);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [price, setPrice] = useState('');
  const [duration, setDuration] = useState('30');
  const [editing, setEditing] = useState(null);
  const [search, setSearch] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(null);
  const busy = saving || deleting !== null;

  function reset() {
    setEditing(null);
    setName('');
    setDescription('');
    setPrice('');
    setDuration('30');
  }

  function edit(row) {
    setEditing(row.id);
    setName(row[nameKey]);
    setDescription(row.description ?? '');
    setPrice(row.price ?? '');
    setDuration(row.durationMinutes ?? '30');
    setError('');
    setMessage('');
  }

  async function save(event) {
    event.preventDefault();
    if (busy) return;
    setSaving(true);
    setError('');
    setMessage('');
    const payload = medicine
      ? { medicineName: name.trim(), description, price }
      : { treatmentName: name.trim(), price, durationMinutes: Number(duration) };
    try {
      if (editing) await api.put(`${path}/${editing}`, payload);
      else await api.post(path, payload);
      reset();
      setMessage(`${label} saved.`);
      resource.reload();
    } catch (failure) {
      setError(failure.response?.data?.message || failure.message);
    } finally {
      setSaving(false);
    }
  }

  async function remove(row) {
    if (busy) return;
    if (
      !window.confirm(
        `Delete ${label.toLowerCase()} "${row[nameKey]}"? This cannot be undone.`,
      )
    ) {
      return;
    }
    setDeleting(row.id);
    setError('');
    setMessage('');
    try {
      await api.delete(`${path}/${row.id}`);
      if (editing === row.id) reset();
      setMessage(`${label} deleted.`);
      resource.reload();
    } catch (failure) {
      setError(failure.response?.data?.message || failure.message);
    } finally {
      setDeleting(null);
    }
  }

  const columns = [
    { label: 'Name', key: nameKey },
    ...(medicine
      ? [
          { label: 'Description', key: 'description' },
          {
            label: 'Price (MMK)',
            render: (row) =>
              row.price == null ? 'Not set' : Number(row.price).toLocaleString(),
          },
        ]
      : [
          { label: 'Price (MMK)', key: 'price' },
          { label: 'Duration (minutes)', key: 'durationMinutes' },
        ]),
    {
      label: 'Actions',
      render: (row) => (
        <div className="d-flex align-items-center gap-2 flex-nowrap">
          <button
            type="button"
            className="btn btn-sm btn-outline-primary"
            disabled={busy}
            onClick={() => edit(row)}
          >
            Edit
          </button>
          <button
            type="button"
            className="btn btn-sm btn-outline-danger"
            disabled={busy}
            onClick={() => remove(row)}
            aria-label={`Delete ${label.toLowerCase()} ${row[nameKey]}`}
          >
            {deleting === row.id ? 'Deleting…' : 'Delete'}
          </button>
        </div>
      ),
    },
  ];

  return (
    <div className="catalog-layout">
      <Panel title={`${editing ? 'Edit' : 'Add'} ${label}`}>
        <form onSubmit={save}>
          <label htmlFor="catalog-name" className="form-label">
            {label} name
          </label>
          <input
            id="catalog-name"
            className="form-control mb-3"
            required
            maxLength={medicine ? 100 : 255}
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
          {medicine ? (
            <>
              <label htmlFor="catalog-description" className="form-label">
                Description
              </label>
              <textarea
                id="catalog-description"
                className="form-control mb-3"
                maxLength={255}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
              <label htmlFor="catalog-price" className="form-label">
                Selling price (MMK)
              </label>
              <input
                id="catalog-price"
                className="form-control mb-3"
                type="number"
                min="0"
                max="99999999.99"
                step="0.01"
                required
                value={price}
                onChange={(e) => setPrice(e.target.value)}
              />
            </>
          ) : (
            <div className="row g-3 mb-3">
              <div className="col-md-6">
                <label htmlFor="catalog-price" className="form-label">
                  Price (MMK)
                </label>
                <input
                  id="catalog-price"
                  className="form-control"
                  type="number"
                  min="0"
                  max="99999999.99"
                  step="0.01"
                  required
                  value={price}
                  onChange={(e) => setPrice(e.target.value)}
                />
              </div>
              <div className="col-md-6">
                <label htmlFor="catalog-duration" className="form-label">
                  Duration (minutes)
                </label>
                <input
                  id="catalog-duration"
                  className="form-control"
                  type="number"
                  min="1"
                  max="2147483647"
                  required
                  value={duration}
                  onChange={(e) => setDuration(e.target.value)}
                />
              </div>
            </div>
          )}
          <button className="btn btn-primary" disabled={busy}>
            {saving ? 'Saving…' : `Save ${label}`}
          </button>
          {editing && (
            <button
              type="button"
              className="btn btn-outline-secondary ms-2"
              onClick={reset}
              disabled={busy}
            >
              Cancel
            </button>
          )}
          {error && (
            <div className="alert alert-danger mt-3" role="alert">
              {error}
            </div>
          )}
          {message && (
            <div className="alert alert-success mt-3" role="status">
              {message}
            </div>
          )}
        </form>
      </Panel>
      <Panel title={medicine ? 'Medicine list' : 'Treatment list'}>
        <input
          className="form-control search mb-3"
          aria-label={`Search ${label}`}
          placeholder={`Search ${label.toLowerCase()} by name`}
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <Resource resource={resource}>
          {(rows) => (
            <Table
              emptyTitle={
                search ? 'No matches found' : `No ${label.toLowerCase()}s added yet`
              }
              emptyMessage={
                search
                  ? 'Try a different name.'
                  : `Use the form to add your first ${label.toLowerCase()}.`
              }
              columns={columns}
              rows={rows.filter((row) =>
                String(row[nameKey]).toLowerCase().includes(search.toLowerCase()),
              )}
            />
          )}
        </Resource>
      </Panel>
    </div>
  );
}
