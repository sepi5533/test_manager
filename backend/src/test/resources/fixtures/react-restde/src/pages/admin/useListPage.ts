import { useEffect, useState } from 'react';

/** a project hook that runs the load callback the screen gives it */
export default function useListPage<D>(options: { load: (search: string) => Promise<D> }) {
  const [data, setData] = useState<D | null>(null);
  useEffect(() => {
    options.load('').then(setData);
  }, []);
  return data;
}
