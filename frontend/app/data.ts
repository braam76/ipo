export const types = ['Материал', 'Рабочее время', 'Оборудование'];
export type Resource = { id: number; name: string; kind: string; unit: string; archived: boolean; used: boolean };
export type Row = { id: number; amount: string };
export type Template = { id: number; name: string; archived: boolean; version: number; rows: Row[] };
export type Visit = {
  id: number; name: string; date: string; templateId: number | null; version: number;
  comment: string; rows: (Row & { norm: string | null })[];
};
export type Store = { visits: Visit[]; resources: Resource[]; templates: Template[] };
export type Enterprise = { id: number; name: string; address: string };
export type Account = { login: string; fullName: string; enterprise: Enterprise };
export type Session = { csrf: string; account: Account | null };
export type Period = { from: string; to: string };

export function today() {
  const date = new Date();
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}

export function message(error: unknown) {
  return error instanceof Error ? error.message : 'Не удалось выполнить запрос';
}

async function request(path: string, options?: RequestInit) {
  const response = await fetch(`/api/${path}`, { cache: 'no-store', ...options }).catch(() => {
    throw new Error('Сервер недоступен. Проверьте подключение и повторите попытку.');
  });
  if (!response.ok) {
    if (path === 'login' && response.status === 401) throw new Error('Неверный логин или пароль');
    if (path !== 'session' && [401, 403].includes(response.status)) {
      window.dispatchEvent(new Event('session-expired'));
      throw new Error('Сеанс завершён');
    }
    const error = await response.json().catch(() => null);
    throw new Error(error?.detail || `Ошибка сервера (${response.status})`);
  }
  return response;
}

export async function get<T>(path: string, signal?: AbortSignal): Promise<T> {
  return (await request(path, { signal })).json();
}

export async function mutate(csrf: string, path: string, method: string, body?: object) {
  const headers = new Headers({ 'X-CSRF-TOKEN': csrf });
  const encoded = body instanceof URLSearchParams;
  if (body && !encoded) headers.set('Content-Type', 'application/json');
  await request(path, { method, headers, body: encoded ? body : JSON.stringify(body) });
}

export async function load(signal?: AbortSignal): Promise<Store> {
  const [resources, templates, visits] = await Promise.all([
    get<Resource[]>('resources', signal), get<Template[]>('templates', signal), get<Visit[]>('visits', signal),
  ]);
  visits.sort((a, b) => b.date.localeCompare(a.date) || b.id - a.id);
  return { resources, templates, visits };
}

export async function download(path: string, filename: string) {
  const response = await request(path);
  const link = document.createElement('a');
  link.href = URL.createObjectURL(await response.blob());
  link.download = `${filename}.xlsx`;
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 30000);
}

export function exceeds(amount: string, norm: string | null) {
  if (!norm || !/^\d{1,12}([.,]\d{1,6})?$/.test(amount)) return false;
  function scaled(value: string) {
    const [whole, fraction = ''] = value.split(/[.,]/);
    return BigInt(whole + fraction.padEnd(6, '0'));
  }
  return scaled(amount) > scaled(norm);
}
