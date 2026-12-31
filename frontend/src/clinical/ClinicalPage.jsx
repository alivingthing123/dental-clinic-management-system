import { PageHeader } from '../components/UI';
import './clinical.css';

export default function ClinicalPage({ title, children }) {
  return (
    <div className="clinical-workspace">
      <PageHeader title={title} />
      {children}
    </div>
  );
}
