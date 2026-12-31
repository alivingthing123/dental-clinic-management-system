import useCoreResource from '../../hooks/useResource';

export function useResource(path) {
  const resource = useCoreResource(path);
  return { ...resource, reload: resource.refresh };
}
