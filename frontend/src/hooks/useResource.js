import { useEffect, useState } from 'react';
import { api, errorMessage } from '../api';

export default function useResource(path) {
  const [revision, setRevision] = useState(0);
  const [result, setResult] = useState({ key: '', data: null, error: '' });
  const key = `${path}:${revision}`;
  useEffect(() => {
    if (!path) return;
    const controller = new AbortController();
    api
      .get(path, { signal: controller.signal })
      .then(({ data }) => {
        if (!controller.signal.aborted) setResult({ key, data, error: '' });
      })
      .catch((error) => {
        if (!controller.signal.aborted)
          setResult({ key, data: null, error: errorMessage(error) });
      });
    return () => controller.abort();
  }, [path, key]);
  return {
    data: result.data,
    error: result.error,
    loading: Boolean(path) && result.key !== key,
    refresh: () => setRevision((value) => value + 1),
  };
}
