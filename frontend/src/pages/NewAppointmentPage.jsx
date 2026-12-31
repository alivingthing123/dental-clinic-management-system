import { useNavigate } from 'react-router-dom';
import AppointmentForm from '../components/AppointmentForm';
import { PageHeader } from '../components/UI';

export default function NewAppointmentPage() {
  const navigate = useNavigate();
  return (
    <>
      <PageHeader
        eyebrow="APPOINTMENT MANAGEMENT"
        title="Book an appointment"
        description="Find time for your patient and keep the clinic day organized."
      />
      <section className="clinic-panel form-panel">
        <AppointmentForm
          onAppointmentCreated={(a) =>
            navigate(`/appointments?date=${a.appointmentDate}`, {
              state: { message: 'Appointment booked successfully.' },
            })
          }
        />
      </section>
    </>
  );
}
