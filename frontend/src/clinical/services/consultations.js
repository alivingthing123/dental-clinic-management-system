import api from './api';

export async function saveConsultation(consultation) {
  const response = await api.post('/medical-records', consultation);
  return response.data;
}
