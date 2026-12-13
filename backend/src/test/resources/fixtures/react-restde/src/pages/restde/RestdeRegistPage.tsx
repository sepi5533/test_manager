import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation } from '@tanstack/react-query';
import { saveRestde, RestdeReq } from '@/api/client';

export default function RestdeRegistPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState<RestdeReq>({ restdeDe: '', restdeNm: '' });
  const mutation = useMutation({ mutationFn: (req: RestdeReq) => saveRestde(req), onSuccess: () => navigate('/restde') });
  const onSave = () => mutation.mutate(form);
  return (
    <form>
      <label htmlFor="restdeDe">휴일일자</label>
      <input id="restdeDe" name="restdeDe" required onChange={(e) => setForm({ ...form, restdeDe: e.target.value })} />
      <label htmlFor="restdeNm">휴일명</label>
      <input id="restdeNm" name="restdeNm" required onChange={(e) => setForm({ ...form, restdeNm: e.target.value })} />
      <button type="button" data-testid="btn-save" onClick={onSave}>저장</button>
    </form>
  );
}
