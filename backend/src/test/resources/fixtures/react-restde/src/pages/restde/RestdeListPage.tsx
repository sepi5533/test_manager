import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { fetchRestdeList } from '@/api/client';

export default function RestdeListPage() {
  const navigate = useNavigate();
  const [searchWrd, setSearchWrd] = useState('');
  const { data } = useQuery({ queryKey: ['restde', searchWrd], queryFn: () => fetchRestdeList(searchWrd) });
  return (
    <div>
      <label htmlFor="searchWrd">검색어</label>
      <input id="searchWrd" name="searchWrd" value={searchWrd} onChange={(e) => setSearchWrd(e.target.value)} />
      <button data-testid="btn-regist" onClick={() => navigate('/restde/new')}>등록</button>
      <ul>{(data?.data ?? []).map((r: any) => <li key={r.restdeId}>{r.restdeNm}</li>)}</ul>
    </div>
  );
}
