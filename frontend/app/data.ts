export const types = ['Материал', 'Рабочее время', 'Оборудование'];
export type Resource = { id: number; name: string; kind: string; unit: string; archived?: boolean; used?: boolean };
export type Row = { id: number; amount: string };
export type Visit = {
  id: number; client: string; service: string; master: string;
  date: string; time: string; revision: number; rows: Row[] | null;
};
export type Store = { visits: Visit[]; resources: Resource[] };

export async function load(): Promise<Store> {
  const [resources, visits] = await Promise.all(['resources', 'visits'].map(async path => {
    const response = await fetch(`/api/${path}`, { cache: 'no-store' });
    if (!response.ok) throw new Error('Не удалось загрузить данные');
    return response.json();
  }));
  return { resources, visits };
}
