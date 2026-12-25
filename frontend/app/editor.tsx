import { useEffect, useRef, useState } from 'react';
import { Check, Trash2, X } from 'lucide-react';
import { Enterprise, Resource, Store, Template, Visit, exceeds, message, mutate, today, types } from './data';

export type Edit =
  | { kind: 'enterprise'; item: Enterprise }
  | { kind: 'resources'; item?: Resource }
  | { kind: 'templates'; item?: Template }
  | { kind: 'visits'; item?: Visit };

const titles = {
  enterprise: ['Настройки предприятия', 'Настройки предприятия'],
  resources: ['Новый ресурс', 'Изменить ресурс'],
  templates: ['Новый шаблон', 'Изменить шаблон'],
  visits: ['Новый визит', 'Изменить визит'],
};

type Line = Visit['rows'][number] & { unused: boolean };

const deltaFormat = new Intl.NumberFormat('ru', { maximumFractionDigits: 6, signDisplay: 'exceptZero' });
const percentFormat = new Intl.NumberFormat('ru', { style: 'percent', maximumFractionDigits: 2, signDisplay: 'exceptZero' });

function deviation(row: Line, unit: string) {
  if (!row.norm || (!row.unused && !/^\d{1,12}([.,]\d{1,6})?$/.test(row.amount))) return null;
  const actual = row.unused ? 0 : Number(row.amount.replace(',', '.'));
  const norm = Number(row.norm);
  const diff = actual - norm;
  return <small className={diff > 0 ? 'warn' : undefined}>
    {diff > 0 && 'Перерасход: '}{deltaFormat.format(diff)} {unit} ({percentFormat.format(diff / norm)})
  </small>;
}

function initialLines(item?: Template | Visit): Line[] {
  return item?.rows.map(row => ({
    id: row.id, amount: row.amount, norm: 'norm' in row ? row.norm as string | null : null,
    unused: Number(row.amount) === 0,
  })) ?? [];
}

export function Editor({ edit, store, csrf, close, saved }: {
  edit: Edit; store: Store; csrf: string; close: () => void; saved: (removed: boolean) => void;
}) {
  const { item, kind } = edit;
  const visit = edit.kind === 'visits' ? edit.item : undefined;
  const template = edit.kind === 'templates' ? edit.item : undefined;
  const resource = edit.kind === 'resources' ? edit.item : undefined;
  const isVisit = kind === 'visits';
  const dialog = useRef<HTMLDialogElement>(null);
  const [dirty, setDirty] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [templateId, setTemplateId] = useState(visit?.templateId ?? null);
  const [lines, setLines] = useState(() => initialLines(visit ?? template));
  const [empty, setEmpty] = useState(visit?.rows.length === 0);
  const selected = store.templates.find(t => t.id === templateId);
  const before = visit ?? template;
  const resources = new Map(store.resources.map(r => [r.id, r]));
  const available = store.resources.filter(r => (!r.archived || before?.rows.some(row => row.id === r.id)) && !lines.some(row => row.id === r.id));
  const over = lines.some(row => !row.unused && exceeds(row.amount, row.norm));
  const linked = resource?.used || (template && store.visits.some(v => v.templateId === template.id));

  useEffect(() => {
    const node = dialog.current!;
    node.showModal();
    return () => node.close();
  }, []);
  useEffect(() => {
    if (!dirty && !busy) return;
    function prevent(event: BeforeUnloadEvent) { event.preventDefault(); event.returnValue = true; }
    window.addEventListener('beforeunload', prevent);
    return () => window.removeEventListener('beforeunload', prevent);
  }, [dirty, busy]);

  function cancel() {
    if (!busy && (!dirty || confirm('Закрыть без сохранения изменений?'))) close();
  }
  function update(next: Line[]) {
    setLines(next);
    setDirty(true);
    setError('');
  }
  function change(id: number, patch: Partial<Line>) {
    update(lines.map(row => row.id === id ? { ...row, ...patch } : row));
  }
  function chooseTemplate(id: number) {
    if (lines.length && !confirm('Заменить текущий расход позициями выбранного шаблона?')) return;
    const next = store.templates.find(t => t.id === id);
    setTemplateId(next?.id ?? null);
    setEmpty(false);
    update(next?.rows.map(row => ({ id: row.id, amount: '', norm: row.amount, unused: false })) ?? []);
  }

  function payload(data: FormData) {
    const read = (key: string) => String(data.get(key) ?? '').trim();
    const name = read('name');
    if (!name) throw new Error('Укажите название');
    if (kind === 'enterprise') {
      const address = read('address');
      if (!address) throw new Error('Укажите адрес');
      return { name, address };
    }
    const archived = data.has('archived');
    if (kind === 'resources') {
      const unit = resource?.used ? resource.unit : read('unit');
      if (!unit) throw new Error('Укажите единицу измерения');
      return { name, kind: resource?.used ? resource.kind : read('kind'), unit, archived };
    }
    if (!lines.length && !empty) throw new Error(isVisit ? 'Добавьте ресурс или отметьте «Без расхода»' : 'Добавьте хотя бы одну норму');
    const rows = lines.map(row => {
      const amount = row.unused ? '0' : row.amount.trim().replace(',', '.');
      if (!row.unused && (!/^\d{1,12}(\.\d{1,6})?$/.test(amount) || Number(amount) <= 0)) {
        throw new Error(`${resources.get(row.id)?.name}: нужно положительное число, до 12 цифр до запятой и 6 после`);
      }
      return { id: row.id, amount };
    });
    if (kind === 'templates') return { name, archived, rows, version: template?.version };
    const comment = read('comment');
    if (over && !comment) throw new Error('Укажите причину перерасхода');
    return { name, date: read('date'), templateId, comment, rows, noUsage: empty,
      version: visit?.version, templateVersion: visit ? undefined : selected?.version };
  }

  async function submit(data?: FormData) {
    if (busy || (!data && !confirm(`Удалить «${item?.name}»? Это действие нельзя отменить.`))) return;
    try {
      const body = data ? payload(data) : undefined;
      setBusy(true);
      setError('');
      const path = item && kind !== 'enterprise' ? `${kind}/${item.id}` : kind;
      await mutate(csrf, path, !data ? 'DELETE' : item ? 'PUT' : 'POST', body);
      saved(!data);
    } catch (reason) {
      setError(message(reason));
      setBusy(false);
    }
  }

  return <dialog ref={dialog} aria-labelledby="editor-title" onCancel={e => { e.preventDefault(); cancel(); }}>
    <form onSubmit={e => { e.preventDefault(); submit(new FormData(e.currentTarget)); }} onChange={() => { setDirty(true); setError(''); }}>
      <header className="spread"><h2 id="editor-title">{titles[kind][item ? 1 : 0]}</h2>
        <button type="button" className="icon" aria-label="Закрыть" disabled={busy} onClick={cancel}><X /></button>
      </header>
      <fieldset disabled={busy} className="fields">
        <div className={isVisit ? 'pair' : ''}>
          <label>Название<input name="name" required defaultValue={item?.name} maxLength={{ enterprise: 120, visits: 150, resources: 70, templates: 100 }[kind]} /></label>
          {isVisit && <label>Дата визита<input required name="date" type="date" max={today()} defaultValue={visit?.date ?? today()} /></label>}
        </div>
        {edit.kind === 'enterprise' && <label>Адрес<input name="address" required maxLength={200} defaultValue={edit.item.address} /></label>}
        {kind === 'resources' && <>
          <div className="pair">
            <label>Вид ресурса<select name="kind" disabled={resource?.used} defaultValue={resource?.kind}>{types.map(type => <option key={type}>{type}</option>)}</select></label>
            <label>Единица измерения<input name="unit" disabled={resource?.used} required maxLength={8} defaultValue={resource?.unit} placeholder="Например, мл" /></label>
          </div>
          {resource?.used && <small>Ресурс уже используется. Вид и единицу измерения изменить нельзя.</small>}
        </>}
        {isVisit && <label>Шаблон норм<select value={templateId ?? ''} disabled={!!visit} onChange={e => chooseTemplate(Number(e.target.value))}>
          <option value="">Без шаблона</option>
          {store.templates.map(t => {
            const blocked = t.archived || t.rows.some(row => resources.get(row.id)?.archived);
            return <option key={t.id} value={t.id} disabled={blocked}>{t.name}{blocked ? ' (в архиве или есть архивные ресурсы)' : ''}</option>;
          })}
        </select>{visit && <small>Шаблон и нормы зафиксированы при создании визита.</small>}</label>}
        {(isVisit || kind === 'templates') && <section className="lines">
          <div className="spread"><h3>{isVisit ? 'Расход ресурсов' : 'Нормы на один визит'}</h3>
            {isVisit && !templateId && !lines.length && <label className="check"><input type="checkbox" checked={empty} onChange={e => setEmpty(e.target.checked)} />Без расхода</label>}
          </div>
          {lines.map(row => {
            const r = resources.get(row.id)!;
            return <div key={row.id} className="line">
              <div><strong>{r.name}{r.archived && ' (архив)'}</strong>
                <small>{isVisit ? row.norm ? `Норма: ${row.norm.replace('.', ',')} ${r.unit}` : 'Без нормы' : r.kind}</small>
                {deviation(row, r.unit)}
              </div>
              <label>{isVisit ? 'Факт' : 'Норма'}, {r.unit}<input inputMode="decimal" aria-label={`${isVisit ? 'Факт' : 'Норма'}: ${r.name}, ${r.unit}`} value={row.unused ? '0' : row.amount} required disabled={row.unused} onChange={e => change(row.id, { amount: e.target.value })} /></label>
              {row.norm ? <label className="check"><input type="checkbox" checked={row.unused} onChange={e => change(row.id, { unused: e.target.checked, amount: row.amount === '0' ? '' : row.amount })} />Не использован</label>
                : <button type="button" className="icon danger" aria-label={`Убрать ${r.name}`} onClick={() => update(lines.filter(l => l.id !== row.id))}><X /></button>}
            </div>;
          })}
          {!empty && <select aria-label="Добавить ресурс" disabled={!available.length} value="" onChange={e => update([...lines, { id: Number(e.target.value), norm: null, amount: '', unused: false }])}>
            <option value="" disabled>{available.length ? '+ Добавить ресурс' : 'Нет доступных ресурсов'}</option>
            {available.map(r => <option key={r.id} value={r.id}>{r.name}, {r.unit}</option>)}
          </select>}
        </section>}
        {isVisit && <label>{over ? 'Причина перерасхода (обязательно)' : 'Комментарий'}<textarea name="comment" required={over} maxLength={500} defaultValue={visit?.comment} rows={2} /></label>}
        {(template || resource) && <label className="check"><input type="checkbox" name="archived" defaultChecked={(template ?? resource)?.archived} />В архиве</label>}
        {linked && <small>Удаление недоступно: есть связанные записи. Можно перенести в архив.</small>}
      </fieldset>
      <footer>{error && <p role="alert">{error}</p>}
        <div className="actions">{item && kind !== 'enterprise' && !linked && <button className="danger" type="button" disabled={busy} onClick={() => submit()}><Trash2 />Удалить</button>}
          <button type="button" disabled={busy} onClick={cancel}>Отмена</button>
          <button className="primary" disabled={busy}><Check />{busy ? 'Сохранение…' : 'Сохранить'}</button>
        </div>
      </footer>
    </form>
  </dialog>;
}
