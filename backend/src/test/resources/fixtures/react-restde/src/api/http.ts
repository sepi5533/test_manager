/** one wrapper every API goes through: all calls sit on the same line here */
export function request<T>(url: string): Promise<T> {
  return fetch(url).then((r) => r.json() as Promise<T>);
}

export function fetchCodes() {
  return request<string[]>('/api/codes');
}

export function fetchHistory(search: string) {
  return request<string[]>(`/api/approvals/history/list?${search}`);
}
