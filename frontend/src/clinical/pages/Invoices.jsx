import { useMemo, useState } from 'react';
import { Panel, Resource, Table, Status } from '../components/Common';
import { useResource } from '../hooks/useResource';
import api from '../services/api';
import InvoiceItemRow from '../components/InvoiceItemRow';
import { formatMoney } from '../utils/format';

const createInvoiceItem = () => ({
  itemType: 'TREATMENT',
  catalogId: '',
  itemName: '',
  quantity: '1',
  unitPrice: '',
});

export default function Invoices() {
  const invoices = useResource('/invoices');
  const records = useResource('/invoices/records');
  const patients = useResource('/invoices/patients');
  const medicines = useResource('/medicines');
  const treatments = useResource('/treatments');

  const [patientId, setPatientId] = useState('');
  const [recordId, setRecordId] = useState('');
  const [paymentStatus, setPaymentStatus] = useState('UNPAID');
  const [items, setItems] = useState([createInvoiceItem()]);
  const [saving, setSaving] = useState(false);
  const [updating, setUpdating] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [selected, setSelected] = useState(null);
  const [editing, setEditing] = useState(null);
  const [editStatus, setEditStatus] = useState('UNPAID');
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [dateFilter, setDateFilter] = useState('');
  const details = useResource(selected ? `/invoices/${selected.id}/items` : null);

  const invoiceRows = useMemo(
    () => (Array.isArray(invoices.data) ? invoices.data : []),
    [invoices.data],
  );

  
const filteredInvoices = useMemo(() => {
  const q = searchQuery.trim().toLowerCase();

  return invoiceRows.filter((row) => {
    const matchesStatus =
      statusFilter === 'ALL' ||
      String(row.payment_status ?? '').toUpperCase() === statusFilter;

    if (!matchesStatus) return false;

    // Patient name / Invoice ID search
    const idText = `#${row.id ?? ''}`.toLowerCase();
    const rawIdText = String(row.id ?? '').toLowerCase();
    const patientName = String(row.patient_name ?? '').toLowerCase();

    const matchesSearch =
      !q ||
      idText.includes(q) ||
      rawIdText.includes(q) ||
      patientName.includes(q);

    // Invoice date filter
    const invoiceDate = String(
      row.invoice_date ?? row.created_at ?? row.createdAt ?? ''
    ).slice(0, 10);

    const matchesDate =
      !dateFilter || invoiceDate === dateFilter;

    return matchesSearch && matchesDate;
  });
}, [invoiceRows, searchQuery, statusFilter, dateFilter]);


  
const hasActiveFilter =
  searchQuery.trim().length > 0 ||
  statusFilter !== 'ALL' ||
  dateFilter !== '';

function clearFilters() {
  setSearchQuery('');
  setStatusFilter('ALL');
  setDateFilter('');
}


  const total = items.reduce(
    (sum, item) => sum + Number(item.quantity) * Number(item.unitPrice),
    0,
  );

  function changeItem(index, field, value) {
    setItems((previous) =>
      previous.map((item, i) =>
        i === index
          ? {
              ...item,
              [field]: value,
              ...(field === 'itemType'
                ? { catalogId: '', itemName: '', unitPrice: '' }
                : {}),
            }
          : item,
      ),
    );
  }

  function selectCatalogItem(index, type, id) {
    const rows = type === 'MEDICINE' ? medicines.data : treatments.data;
    const catalogItem = rows?.find((row) => String(row.id) === id);
    if (!catalogItem) {
      setItems((previous) =>
        previous.map((item, i) =>
          i === index ? { ...item, catalogId: '', itemName: '', unitPrice: '' } : item,
        ),
      );
      return;
    }
    setItems((previous) =>
      previous.map((item, i) =>
        i === index
          ? {
              ...item,
              catalogId: id,
              itemName:
                type === 'MEDICINE'
                  ? catalogItem.medicineName
                  : catalogItem.treatmentName,
              unitPrice: String(catalogItem.price ?? ''),
            }
          : item,
      ),
    );
  }

  function openEdit(row) {
    setEditing(row);
    setEditStatus(row.payment_status || 'UNPAID');
    setError('');
    setMessage('');
  }

  async function saveEdit(event) {
    event.preventDefault();
    if (!editing || updating) return;
    setUpdating(true);
    setError('');
    setMessage('');
    try {
      await api.patch(`/invoices/${editing.id}/pay`, {
        paymentStatus: editStatus,
      });
      setMessage(`Invoice #${editing.id} updated.`);
      if (selected?.id === editing.id) {
        setSelected((current) =>
          current ? { ...current, payment_status: editStatus } : null,
        );
      }
      setEditing(null);
      invoices.reload();
    } catch (failure) {
      setError(failure.response?.data?.message || failure.message);
    } finally {
      setUpdating(false);
    }
  }

  async function save(event) {
    event.preventDefault();
    if (saving) return;
    setSaving(true);
    setError('');
    setMessage('');
    try {
      const response = await api.post('/invoices', {
        patientId: Number(patientId),
        recordId: recordId ? Number(recordId) : null,
        paymentStatus,
        items: items.map((item) => ({
          ...item,
          catalogId: item.catalogId ? Number(item.catalogId) : null,
          quantity: Number(item.quantity),
          unitPrice: item.unitPrice,
        })),
      });
      setMessage(`Invoice #${response.data.id} saved.`);
      setItems([createInvoiceItem()]);
      setRecordId('');
      setPatientId('');
      setPaymentStatus('UNPAID');
      invoices.reload();
    } catch (failure) {
      setError(failure.response?.data?.message || failure.message);
    } finally {
      setSaving(false);
    }
  }
 
async function handleRecordChange(nextRecordId) {
  setRecordId(nextRecordId);
  setError('');

  if (!nextRecordId) {
    setItems([createInvoiceItem()]);
    return;
  }

  try {
    const { data } = await api.get(
      `/invoices/records/${nextRecordId}/items`
    );

    const mapped = [];

    // 1. Doctor ရွေးထားတဲ့ Treatments
    const recordTreatments = Array.isArray(data?.treatments)
      ? data.treatments
      : [];

    for (const t of recordTreatments) {
      const id = t.treatment_id ?? t.treatmentId ?? t.catalogId ?? t.id;

      const name =
        t.treatment_name ?? t.treatmentName ?? t.name ?? '';

      const catalog = treatments.data?.find(
        (row) => String(row.id) === String(id)
      );

      mapped.push({
        itemType: 'TREATMENT',
        catalogId: String(id ?? ''),
        itemName: name || catalog?.treatmentName || '',
        quantity: String(t.quantity ?? 1),
        unitPrice: String(t.price ?? catalog?.price ?? ''),
      });
    }

    // 2. Doctor ရွေးထားတဲ့ Medicines
    const recordMedicines = Array.isArray(data?.prescriptions)
      ? data.prescriptions
      : Array.isArray(data?.medicines)
        ? data.medicines
        : Array.isArray(data?.medications)
          ? data.medications
          : [];

    for (const m of recordMedicines) {
      const id = m.medicine_id ?? m.medicineId ?? m.catalogId ?? m.id;

      const name =
        m.medicine_name ?? m.medicineName ?? m.name ?? '';

      const catalog = medicines.data?.find(
        (row) => String(row.id) === String(id)
      );

      mapped.push({
        itemType: 'MEDICINE',
        catalogId: String(id ?? ''),
        itemName: name || catalog?.medicineName || '',
        quantity: String(m.quantity ?? 1),
        unitPrice: String(m.price ?? catalog?.price ?? ''),
      });
    }

    // 3. Data မရှိရင် default row ပြမယ်
    setItems(mapped.length > 0 ? mapped : [createInvoiceItem()]);

  } catch (failure) {
    setItems([createInvoiceItem()]);
    setError(
      failure.response?.data?.message || failure.message
    );
  }
}

  return (
    <>
      <Panel title="New invoice">
        <form onSubmit={save}>
          <Resource resource={patients}>
            {(rows) => (
              <>
                <label className="form-label" htmlFor="invoice-patient">
                  Patient name *
                </label>
                <select
                  id="invoice-patient"
                  className="form-select mb-3"
                  required
                  value={patientId}
                  onChange={(e) => {
                    setPatientId(e.target.value);
                    setRecordId('');
                  }}
                >
                  <option value="">Select existing patient</option>
                  {rows.map((patient) => (
                    <option key={patient.id} value={patient.id}>
                      {patient.name} · {patient.phone || `P${patient.id}`}
                    </option>
                  ))}
                </select>
                {!rows.length && (
                  <p className="text-muted">
                    Register a patient before creating their first invoice.
                  </p>
                )}
              </>
            )}
          </Resource>
          <Resource resource={records}>
            {(rows) => (
              <>
                <label className="form-label" htmlFor="invoice-record">
                  Linked medical record
                </label>
                <select
                  id="invoice-record"
                  className="form-select mb-3"
                  value={recordId}
                  onChange={(e) => handleRecordChange(e.target.value)}
                >
                  <option value="">No medical record</option>
                  {rows
                    .filter((record) => String(record.patient_id) === patientId)
                    .map((record) => (
                      <option key={record.id} value={record.id}>
                        #{record.id} · {record.patient_name} · {record.record_date}
                      </option>
                    ))}
                </select>
              </>
            )}
          </Resource>
          <h3 className="section-label">Invoice items</h3>
          {items.map((item, index) => (
            <InvoiceItemRow
              key={index}
              item={item}
              index={index}
              medicines={medicines.data}
              treatments={treatments.data}
              canRemove={items.length > 1}
              onChange={changeItem}
              onSelect={selectCatalogItem}
              onRemove={(index) =>
                setItems((current) => current.filter((_, position) => position !== index))
              }
            />
          ))}
          <button
            type="button"
            className="btn btn-outline-primary btn-sm"
            disabled={items.length >= 50}
            onClick={() => setItems((old) => [...old, createInvoiceItem()])}
          >
            + Add item
          </button>
          <div className="row g-3 mt-3 align-items-end invoice-total">
            <div className="col-md-4">
              <label htmlFor="payment-status" className="form-label">
                Payment status
              </label>
              <select
                id="payment-status"
                className="form-select"
                value={paymentStatus}
                onChange={(e) => setPaymentStatus(e.target.value)}
              >
                <option value="UNPAID">Unpaid</option>
                <option value="PAID">Paid</option>
              </select>
            </div>
            <div className="col-md-4">
              <strong>Total: {formatMoney(total)} MMK</strong>
            </div>
            <div className="col-md-4 text-md-end">
              <button
                className="btn btn-primary"
                disabled={
                  saving ||
                  !patientId ||
                  items.some((item) => !item.itemName || item.unitPrice === '')
                }
              >
                {saving ? 'Saving…' : 'Save invoice'}
              </button>
            </div>
          </div>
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
      <Panel title="Invoice history">
        <Resource resource={invoices}>
          {() => (
            <>
              <div className="d-flex flex-wrap gap-2 align-items-center mb-3">
                <input
                  type="search"
                  className="form-control"
                  style={{ maxWidth: '280px' }}
                  placeholder="Search patient name or #ID..."
                  aria-label="Search patient name or invoice ID"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                />
                <input
                  type="date"
                  className="form-control"
                  style={{ maxWidth: '180px' }}
                  value={dateFilter}
                  onChange={(e) => setDateFilter(e.target.value)}
                />
                <select
                  className="form-select"
                  style={{ maxWidth: '180px' }}
                  aria-label="Filter by payment status"
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                >
                  <option value="ALL">All statuses</option>
                  <option value="UNPAID">Unpaid</option>
                  <option value="PAID">Paid</option>
                </select>
                {hasActiveFilter && (
                  <button
                    type="button"
                    className="btn btn-outline-secondary btn-sm"
                    onClick={clearFilters}
                  >
                    Clear
                  </button>
                )}
                <span className="text-muted ms-auto small">
                  Showing {filteredInvoices.length} of {invoiceRows.length}
                </span>
              </div>
              {hasActiveFilter && filteredInvoices.length === 0 ? (
                <div className="text-center py-4 text-muted">
                  <div className="mb-2">No matching invoices found.</div>
                  <button
                    type="button"
                    className="btn btn-sm btn-outline-primary"
                    onClick={clearFilters}
                  >
                    Clear filters
                  </button>
                </div>
              ) : (
                <Table
                  emptyTitle="No invoices yet"
                  emptyMessage="Saved invoices will appear here. Create your first one using the form above."
                  rows={filteredInvoices}
                  columns={[
                    { label: 'Invoice', key: 'id' },
                    { label: 'Patient', key: 'patient_name' },
                    {
                      label: 'Total (MMK)',
                      render: (row) => formatMoney(row.total_amount),
                    },
                    {
                      label: 'Status',
                      render: (row) => <Status value={row.payment_status} />,
                    },
                    {
                      label: 'Actions',
                      render: (row) => (
                        <div className="d-flex gap-2">
                          <button
                            className="btn btn-sm btn-primary"
                            onClick={() => setSelected(row)}
                          >
                            View
                          </button>
                          <button
                            type="button"
                            className="btn btn-sm btn-outline-primary"
                            onClick={() => openEdit(row)}
                          >
                            Edit
                          </button>
                        </div>
                      ),
                    },
                  ]}
                />
              )}
            </>
          )}
        </Resource>
      </Panel>
      {editing && (
        <Panel
          title={`Edit Invoice #${editing.id} · ${editing.patient_name}`}
          action={
            <button
              type="button"
              className="btn btn-sm btn-outline-secondary"
              onClick={() => setEditing(null)}
            >
              Close
            </button>
          }
        >
          <form onSubmit={saveEdit}>
            <div className="row g-3 align-items-end">
              <div className="col-md-4">
                <label htmlFor="edit-payment-status" className="form-label">
                  Payment status
                </label>
                <select
                  id="edit-payment-status"
                  className="form-select"
                  value={editStatus}
                  onChange={(e) => setEditStatus(e.target.value)}
                >
                  <option value="UNPAID">Unpaid</option>
                  <option value="PAID">Paid</option>
                </select>
              </div>
              <div className="col-md-4">
                <strong>Total: {formatMoney(editing.total_amount)} MMK</strong>
              </div>
              <div className="col-md-4 text-md-end">
                <button className="btn btn-primary" disabled={updating}>
                  {updating ? 'Saving…' : 'Update status'}
                </button>
              </div>
            </div>
          </form>
        </Panel>
      )}
      {selected && (
        <div className="invoice-print">
          <Panel
            title={`Invoice #${selected.id} · ${selected.patient_name}`}
            action={
              <div className="d-flex gap-2">
                <button className="btn btn-sm btn-primary" onClick={() => window.print()}>
                  Print
                </button>
                <button
                  className="btn btn-sm btn-outline-secondary"
                  onClick={() => setSelected(null)}
                >
                  Close
                </button>
              </div>
            }
          >
            <Resource resource={details}>
              {(rows) => (
                <Table
                  rows={rows}
                  columns={[
                    { label: 'Item', key: 'item_name' },
                    { label: 'Quantity', key: 'quantity' },
                    {
                      label: 'Price',
                      render: (row) => formatMoney(row.unit_price),
                    },
                    {
                      label: 'Subtotal',
                      render: (row) => formatMoney(row.subtotal),
                    },
                  ]}
                />
              )}
            </Resource>
            <p className="text-end mt-3">
              <strong>Total: {formatMoney(selected.total_amount)}</strong>
            </p>
          </Panel>
        </div>
      )}
    </>
  );
}