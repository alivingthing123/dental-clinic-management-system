import { useNavigate } from 'react-router-dom';
import PatientRegister from '../components/PatientRegister';
import { PageHeader } from '../components/UI';

export default function PatientRegisterPage() {
  const navigate = useNavigate();
  return (
    <>
      <PageHeader
        eyebrow="PATIENT MANAGEMENT"
        title="Register a patient"
        description="Start a patient record with contact details and medical history."
      />
      <section className="clinic-panel form-panel">
        <PatientRegister
          onPatientAdded={(p) =>
            navigate(`/patients/${p.id}`, {
              state: { message: 'Patient registered successfully.' },
            })
          }
          onCancel={() => navigate('/patients')}
        />
      </section>
    </>
  );
}
