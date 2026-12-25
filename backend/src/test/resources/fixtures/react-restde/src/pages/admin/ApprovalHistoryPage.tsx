import { useEffect } from 'react';
import { fetchCodes, fetchHistory } from '../../api/http';
import useListPage from './useListPage';

export default function ApprovalHistoryPage() {
  useEffect(() => {
    fetchCodes();
  }, []);
  const list = useListPage({ load: (search) => fetchHistory(search) });
  return <div>history {String(list)}</div>;
}
