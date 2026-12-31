import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Panel, Resource } from '../../components/Common';
import { useResource } from '../../hooks/useResource';
import { saveConsultation } from '../../services/consultations';

const newDiagnosis = () => ({
  name: '',
  description: '',
});

const newPrescriptionItem = () => ({
  medicineId: '',
  dosage: '',
  frequency: '',
  duration: '',
  quantity: '1',
});

function DiagnosisFields({ diagnoses, onChange, onAdd, onRemove }) {
  return (
    <Panel
      title="Add Diagnosis"
      action={
        <button type="button" className="btn btn-sm btn-outline-primary" onClick={onAdd}>
          + Add diagnosis
        </button>
      }
    >
      {diagnoses.map((diagnosis, index) => (
        <div className="form-block" key={index}>
          <label htmlFor={`diagnosis-${index}`} className="form-label">
            Diagnosis *
          </label>
          <input
            id={`diagnosis-${index}`}
            required
            maxLength={255}
            className="form-control"
            value={diagnosis.name}
            onChange={(event) => onChange(index, 'name', event.target.value)}
          />
          <label htmlFor={`diagnosis-description-${index}`} className="form-label mt-3">
            Description
          </label>
          <textarea
            id={`diagnosis-description-${index}`}
            className="form-control"
            rows={3}
            maxLength={10000}
            value={diagnosis.description}
            onChange={(event) => onChange(index, 'description', event.target.value)}
          />
          {diagnoses.length > 1 && (
            <button
              type="button"
              className="btn btn-sm btn-outline-danger mt-2"
              onClick={() => onRemove(index)}
            >
              Remove
            </button>
          )}
        </div>
      ))}
    </Panel>
  );
}

function PrescriptionFields({
  medicines,
  items,
  instructions,
  onChange,
  onAdd,
  onRemove,
  onInstructionsChange,
}) {
  return (
    <Panel
      title="Prescription"
      action={
        <button type="button" className="btn btn-sm btn-outline-primary" onClick={onAdd}>
          + Add medicine
        </button>
      }
    >
      <Resource resource={medicines}>
        {(options) => (
          <>
            {!items.length && <p className="text-muted">No prescription added.</p>}
            {items.map((item, index) => (
              <div className="form-block" key={index}>
                <label htmlFor={`medicine-${index}`} className="form-label">
                  Medicine *
                </label>
                <select
                  id={`medicine-${index}`}
                  required
                  className="form-select"
                  value={item.medicineId}
                  onChange={(event) => onChange(index, 'medicineId', event.target.value)}
                >
                  <option value="">Select medicine</option>
                  {options.map((medicine) => (
                    <option key={medicine.id} value={medicine.id}>
                      {medicine.medicineName}
                    </option>
                  ))}
                </select>
                
                <div className="row g-3 mt-1">
                  {['dosage', 'frequency', 'duration'].map((field) => (
                    <div className="col-md-3" key={field}>
                      <label
                        htmlFor={`medicine-${index}-${field}`}
                        className="form-label text-capitalize"
                      >
                        {field} *
                      </label>
                      <input
                        id={`medicine-${index}-${field}`}
                        required
                        maxLength={50}
                        className="form-control"
                        value={item[field]}
                        onChange={(event) =>
                          onChange(index, field, event.target.value)
                        }
                      />
                    </div>
                  ))}

                  <div className="col-md-3">
                    <label
                      htmlFor={`medicine-${index}-quantity`}
                      className="form-label"
                    >
                      Quantity *
                    </label>
                    <input
                      id={`medicine-${index}-quantity`}
                      type="number"
                      min="1"
                      max="10000"
                      step="1"
                      required
                      className="form-control"
                      value={item.quantity}
                      onChange={(event) =>
                        onChange(index, 'quantity', event.target.value)
                      }
                    />
                  </div>
                </div>

                <button
                  type="button"
                  className="btn btn-sm btn-outline-danger mt-3"
                  onClick={() => onRemove(index)}
                >
                  Remove medicine
                </button>
              </div>
            ))}
          </>
        )}
      </Resource>
      {items.length > 0 && (
        <>
          <label htmlFor="prescription-instructions" className="form-label">
            Instructions
          </label>
          <textarea
            id="prescription-instructions"
            className="form-control"
            maxLength={10000}
            value={instructions}
            onChange={(event) => onInstructionsChange(event.target.value)}
          />
        </>
      )}
    </Panel>
  );
}

export default function Consultation() {
  const { appointmentId, patientId } = useParams();
  const navigate = useNavigate();
  const treatments = useResource('/treatments');
  const medicines = useResource('/medicines');
  const [diagnoses, setDiagnoses] = useState([newDiagnosis()]);
  const [selectedTreatmentIds, setSelectedTreatmentIds] = useState([]);
  const [prescriptionItems, setPrescriptionItems] = useState([]);
  const [instructions, setInstructions] = useState('');
  const [treatmentNotes, setTreatmentNotes] = useState('');
  const [clinicalNotes, setClinicalNotes] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  function updateDiagnosis(index, field, value) {
    setDiagnoses((current) =>
      current.map((diagnosis, position) =>
        position === index ? { ...diagnosis, [field]: value } : diagnosis,
      ),
    );
  }

  function updatePrescriptionItem(index, field, value) {
    setPrescriptionItems((current) =>
      current.map((item, position) =>
        position === index ? { ...item, [field]: value } : item,
      ),
    );
  }

  function toggleTreatment(treatmentId, checked) {
    setSelectedTreatmentIds((current) =>
      checked ? [...current, treatmentId] : current.filter((id) => id !== treatmentId),
    );
  }

  async function submit(event) {
    event.preventDefault();
    if (saving) return;

    const hasIncompleteDiagnosis = diagnoses.some((diagnosis) => !diagnosis.name.trim());
    const hasIncompletePrescription = prescriptionItems.some(
  (item) =>
    !item.medicineId ||
    !item.dosage.trim() ||
    !item.frequency.trim() ||
    !item.duration.trim() ||
    !item.quantity ||
    Number(item.quantity) < 1 ||
    !Number.isInteger(Number(item.quantity))
);

    setSaving(true);
    setError('');
    try {
      
      const prescription = prescriptionItems.length
        ? {
            instructions,
            items: prescriptionItems.map((item) => ({
              ...item,
              medicineId: Number(item.medicineId),
              quantity: Number(item.quantity),
            })),
          }
        : null;

      const result = await saveConsultation({
        appointmentId: Number(appointmentId),
        diagnoses,
        treatmentIds: selectedTreatmentIds,
        treatmentNotes,
        clinicalNotes,
        prescription,
      });
      navigate(`/medical-records/${result.id}`);
    } catch (error) {
      setError(
        error.response?.status === 409
          ? 'A consultation already exists for this appointment.'
          : error.response?.data?.message || error.message,
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <>
      <Link className="back-link" to="/queue">
        ← Back to daily queue
      </Link>
      <div className="patient-banner">
        <strong>Patient P{patientId}</strong>
        <span>Appointment #{appointmentId}</span>
        <Link to={`/medical-records/patients/${patientId}`}>View medical history</Link>
      </div>
      <form onSubmit={submit}>
        <DiagnosisFields
          diagnoses={diagnoses}
          onChange={updateDiagnosis}
          onAdd={() => setDiagnoses((current) => [...current, newDiagnosis()])}
          onRemove={(index) =>
            setDiagnoses((current) => current.filter((_, position) => position !== index))
          }
        />
        <Panel title="Add Treatment">
          <Resource resource={treatments}>
            {(options) => (
              <div className="treatment-list">
                {options.map((treatment) => (
                  <label key={treatment.id} className="treatment-choice">
                    <input
                      type="checkbox"
                      className="form-check-input"
                      checked={selectedTreatmentIds.includes(treatment.id)}
                      onChange={(event) =>
                        toggleTreatment(treatment.id, event.target.checked)
                      }
                    />
                    <span>{treatment.treatmentName}</span>
                    <small>{Number(treatment.price).toLocaleString()}</small>
                  </label>
                ))}
              </div>
            )}
          </Resource>
          <label htmlFor="treatment-notes" className="form-label mt-3">
            Treatment notes
          </label>
          <textarea
            id="treatment-notes"
            className="form-control"
            rows={3}
            maxLength={10000}
            value={treatmentNotes}
            onChange={(event) => setTreatmentNotes(event.target.value)}
          />
        </Panel>
        <PrescriptionFields
          medicines={medicines}
          items={prescriptionItems}
          instructions={instructions}
          onChange={updatePrescriptionItem}
          onInstructionsChange={setInstructions}
          onAdd={() =>
            setPrescriptionItems((current) => [...current, newPrescriptionItem()])
          }
          onRemove={(index) =>
            setPrescriptionItems((current) =>
              current.filter((_, position) => position !== index),
            )
          }
        />
        <Panel title="Clinical Notes">
          <textarea
            aria-label="Clinical notes"
            className="form-control"
            rows={5}
            maxLength={10000}
            value={clinicalNotes}
            onChange={(event) => setClinicalNotes(event.target.value)}
          />
        </Panel>
        {error && (
          <div role="alert" className="alert alert-danger">
            {error}
          </div>
        )}
        <div className="form-actions">
          <Link to="/queue" className="btn btn-outline-secondary">
            Cancel
          </Link>
          <button
            className="btn btn-primary"
            disabled={saving || !treatments.data || !medicines.data}
          >
            {saving ? 'Saving…' : 'Save Consultation'}
          </button>
        </div>
      </form>
    </>
  );
}
