import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Panel, Resource, Table } from '../../components/Common';
import { useResource } from '../../hooks/useResource';

const sections = ['Diagnoses', 'Treatment History', 'Prescriptions', 'Clinical Notes'];
const diagnosisColumns = [
  { label: 'Diagnosis', key: 'diagnosisName' },
  { label: 'Description', key: 'description' },
];

function Prescriptions({ prescriptions, medicines }) {
  if (!prescriptions.length) {
    return <p className="empty-state">No prescriptions.</p>;
  }

  const columns = [
    {
      label: 'Medicine',
      render: (item) =>
        medicines?.find((medicine) => medicine.id === item.medicineId)?.medicineName ||
        `#${item.medicineId}`,
    },
    { label: 'Dosage', key: 'dosage' },
    { label: 'Frequency', key: 'frequency' },
    { label: 'Duration', key: 'duration' },
  ];

  return prescriptions.map(({ prescription, items }, index) => (
    <div key={prescription.id ?? index}>
      <p className="notes">{prescription.instructions}</p>
      <Table rows={items} columns={columns} />
    </div>
  ));
}

export default function RecordDetail() {
  const { id } = useParams();
  const recordDetails = useResource(`/medical-records/${id}`);
  const patients = useResource('/patients');
  const treatments = useResource('/treatments');
  const medicines = useResource('/medicines');
  const [selectedSection, setSelectedSection] = useState('Diagnoses');

  const treatmentColumns = [
    {
      label: 'Treatment',
      render: (treatment) =>
        treatments.data?.find((option) => option.id === treatment.treatmentId)
          ?.treatmentName || `#${treatment.treatmentId}`,
    },
  ];

  return (
    <Resource resource={recordDetails}>
      {({ record, diagnoses, treatments: recordedTreatments, prescriptions }) => {
        const matchedPatient = patients.data?.find(
          (patient) => String(patient.id) === String(record.patientId),
        );
        const patientName =
          record.patientName || record.patient?.name || matchedPatient?.name;
        const patientTitle = patientName
          ? `${patientName} (P${record.patientId})`
          : `Patient P${record.patientId}`;

        return (
          <>
            <Link
              className="back-link"
              to={`/medical-records/patients/${record.patientId}`}
            >
              ← Back to history
            </Link>
            <Panel title={`${patientTitle} · Record #${id}`}>
              <p className="text-muted">Visit date: {record.recordDate}</p>
              <div className="record-tabs" role="group" aria-label="Record sections">
                {sections.map((section) => (
                  <button
                    key={section}
                    className={selectedSection === section ? 'active' : ''}
                    onClick={() => setSelectedSection(section)}
                  >
                    {section}
                  </button>
                ))}
              </div>
              {selectedSection === 'Diagnoses' && (
                <Table rows={diagnoses} columns={diagnosisColumns} />
              )}
              {selectedSection === 'Treatment History' && (
                <>
                  <Table rows={recordedTreatments} columns={treatmentColumns} />
                  <p className="notes">{record.treatmentNotes || 'No treatment notes.'}</p>
                </>
              )}
              {selectedSection === 'Prescriptions' && (
                <Prescriptions prescriptions={prescriptions} medicines={medicines.data} />
              )}
              {selectedSection === 'Clinical Notes' && (
                <p className="notes">{record.clinicalNotes || 'No clinical notes.'}</p>
              )}
            </Panel>
          </>
        );
      }}
    </Resource>
  );
}