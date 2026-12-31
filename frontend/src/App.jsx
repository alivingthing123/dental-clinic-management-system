import { Routes, Route, Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import DashboardLayout from './components/DashboardLayout';
import AuthPage from './pages/AuthPage';
import OverviewPage from './pages/OverviewPage';
import StaffPage from './pages/StaffPage';
import ProfilePage from './pages/ProfilePage';
import PatientListPage from './pages/PatientListPage';
import PatientRegisterPage from './pages/PatientRegisterPage';
import PatientProfilePage from './pages/PatientProfilePage';
import AppointmentListPage from './pages/AppointmentListPage';
import NewAppointmentPage from './pages/NewAppointmentPage';
import QueuePage from './pages/QueuePage';
import './App.css';
import ClinicalPage from './clinical/ClinicalPage';
import Catalog from './clinical/pages/Catalog';
import Invoices from './clinical/pages/Invoices';
import Records from './clinical/pages/medical/Records';
import History from './clinical/pages/medical/History';
import RecordDetail from './clinical/pages/medical/RecordDetail';
import Consultation from './clinical/pages/medical/Consultation';

function Protected({ roles }) {
  const { user, loading, role } = useAuth();
  const location = useLocation();
  if (loading)
    return (
      <div className="app-loading" role="status">
        Loading your workspace…
      </div>
    );
  if (!user) return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  if (roles && !roles.includes(role)) return <Navigate to="/overview" replace />;
  return <Outlet />;
}
export default function App() {
  return (
    <>
      <a className="skip-link" href="#main-content">
        Skip to main content
      </a>
      <Routes>
        <Route path="/login" element={<AuthPage />} />
        <Route element={<Protected />}>
          <Route element={<DashboardLayout />}>
            <Route index element={<Navigate to="/overview" replace />} />
            <Route path="overview" element={<OverviewPage />} />
            <Route path="admin" element={<Navigate to="/overview" replace />} />
            <Route path="doctor" element={<Navigate to="/overview" replace />} />
            <Route path="receptionist" element={<Navigate to="/overview" replace />} />
            <Route path="patients" element={<PatientListPage />} />
            <Route path="patients/:id" element={<PatientProfilePage />} />
            <Route path="appointments" element={<AppointmentListPage />} />
            <Route path="queue" element={<QueuePage />} />
            <Route path="profile" element={<ProfilePage />} />
            <Route element={<Protected roles={['ADMIN', 'RECEPTIONIST']} />}>
              <Route path="patients/register" element={<PatientRegisterPage />} />
              <Route path="appointments/new" element={<NewAppointmentPage />} />
              <Route
                path="invoices"
                element={
                  <ClinicalPage title="Invoices">
                    <Invoices />
                  </ClinicalPage>
                }
              />
            </Route>
            <Route element={<Protected roles={['ADMIN']} />}>
              <Route path="staff" element={<StaffPage />} />
              <Route
                path="medicines"
                element={
                  <ClinicalPage title="Medicines">
                    <Catalog key="medicine" medicine />
                  </ClinicalPage>
                }
              />
              <Route
                path="treatments"
                element={
                  <ClinicalPage title="Treatments">
                    <Catalog key="treatment" />
                  </ClinicalPage>
                }
              />
            </Route>
            <Route element={<Protected roles={['DOCTOR']} />}>
              <Route
                path="medical-records"
                element={
                  <ClinicalPage title="Medical records">
                    <Records />
                  </ClinicalPage>
                }
              />
              <Route
                path="medical-records/patients/:patientId"
                element={
                  <ClinicalPage title="Patient medical history">
                    <History />
                  </ClinicalPage>
                }
              />
              <Route
                path="medical-records/:id"
                element={
                  <ClinicalPage title="Medical record details">
                    <RecordDetail />
                  </ClinicalPage>
                }
              />
              <Route
                path="consultations/:appointmentId/:patientId"
                element={
                  <ClinicalPage title="New consultation">
                    <Consultation />
                  </ClinicalPage>
                }
              />
            </Route>
            <Route
              path="*"
              element={
                <div className="empty-state">
                  <h1>Page not found</h1>
                  <a href="/overview">Return to clinic overview</a>
                </div>
              }
            />
          </Route>
        </Route>
      </Routes>
    </>
  );
}