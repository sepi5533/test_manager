import axios from 'axios';

export const api = axios.create({ baseURL: '/api' });

export interface RestdeReq {
  restdeDe: string;
  restdeNm: string;
  restdeSeCode?: string;
}

export function fetchRestdeList(searchWrd: string) {
  return api.get('/restde/list.do', { params: { searchWrd } });
}

export function saveRestde(req: RestdeReq) {
  return api.post('/restde/save.do', req);
}
