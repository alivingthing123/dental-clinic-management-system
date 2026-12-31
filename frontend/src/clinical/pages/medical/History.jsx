import { Link, useParams } from 'react-router-dom';
import { Panel, Resource, Table } from '../../components/Common';
import { useResource } from '../../hooks/useResource';

const columns = [
  { label: 'Record', key: 'id' },
  { label: 'Date', key: 'recordDate' },
  { label: 'Treatment notes', key: 'treatmentNotes' },
  {
    label: 'Actions',
    render: (record) => (
      <Link className="btn btn-primary btn-sm" to={`/medical-records/${record.id}`}>
        View
      </Link>
    ),
  },
];

export default function History() {
  const { patientId } = useParams();
  const history = useResource(`/patients/${patientId}/medical-records`);

  return (
    <>
      <Link className="back-link" to="/queue">
        ← Back to daily queue
      </Link>
      <Panel title={`Patient history · P${patientId}`}>
        <Resource resource={history}>
          {(records) => <Table rows={records} columns={columns} />}
        </Resource>
      </Panel>
    </>
  );
}
