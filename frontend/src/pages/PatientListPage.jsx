import { Link } from 'react-router-dom';
import useResource from '../hooks/useResource';
import { useAuth } from '../auth/AuthContext';
import PatientList from '../components/PatientList';
import { PageHeader, ResourceState } from '../components/UI';
import Icon from '../components/Icon';

export default function PatientListPage() {
  const patients = useResource('/patients');
  const { canManage } = useAuth();
  return (
    <>
      <PageHeader title="Patients">
        {canManage && (
          <Link className="btn btn-primary" to="/patients/register">
            <Icon name="plus" size={18} /> Register patient
          </Link>
        )}
      </PageHeader>
      <section className="clinic-panel">
        <ResourceState {...patients}>
          <PatientList patients={patients.data || []} />
        </ResourceState>
      </section>
    </>
  );
}
