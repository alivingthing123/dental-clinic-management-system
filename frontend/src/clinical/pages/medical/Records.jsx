import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Panel, Resource, Table } from '../../components/Common';
import { useResource } from '../../hooks/useResource';

function getPatientName(record, patientsMap) {
  return (
    record.patientName ||
    record.patient?.name ||
    patientsMap.get(String(record.patientId)) ||
    ''
  );
}

export default function Records() {
  const resource = useResource('/medical-records');
  const patients = useResource('/patients');
  const [search, setSearch] = useState('');

  const patientsMap = new Map(
    (patients.data ?? []).map((patient) => [String(patient.id), patient.name]),
  );

  const columns = [
    { label: 'Record', render: (record) => `#${record.id}` },
    {
      label: 'Patient',
      render: (record) => {
        const patientName = getPatientName(record, patientsMap);
        return (
          <Link to={`/medical-records/patients/${record.patientId}`}>
            {patientName ? `${patientName} (P${record.patientId})` : `Patient P${record.patientId}`}
          </Link>
        );
      },
    },
    { label: 'Date', key: 'recordDate' },
    { label: 'Treatment notes', key: 'treatmentNotes' },
    {
      label: 'Actions',
      render: (record) => (
        <Link className="btn btn-sm btn-primary" to={`/medical-records/${record.id}`}>
          View record
        </Link>
      ),
    },
  ];

  return (
    <Panel title="Your medical records">
      <input
        className="form-control search mb-3"
        type="search"
        aria-label="Search medical records"
        placeholder="Search by patient ID, record number, date, or notes"
        value={search}
        onChange={(event) => setSearch(event.target.value)}
      />
      <Resource resource={resource}>
        {(records) => (
          <Table
            rows={records.filter((record) => {
              const patientName = getPatientName(record, patientsMap);
              return `#${record.id} P${record.patientId} ${patientName} ${record.recordDate ?? ''} ${record.treatmentNotes ?? ''}`
                .toLowerCase()
                .includes(search.trim().toLowerCase());
            })}
            columns={columns}
            emptyTitle={search ? 'No matching records' : 'No medical records yet'}
            emptyMessage={
              search
                ? 'Try a different patient ID or record number.'
                : 'Saved consultations will appear here. Open Patient queue to start a consultation.'
            }
          />
        )}
      </Resource>
    </Panel>
  );
}