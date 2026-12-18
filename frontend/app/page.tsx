'use client';

import { useEffect, useRef, useState } from 'react';
import { Boxes, CalendarDays, Check, ChevronRight, ClipboardList, Download, FileSpreadsheet, Layers, Pencil, Plus, Search, Trash2, X } from 'lucide-react';
import { load, Resource, Row, Store, types, Visit } from './data';

type Save = (path: string, method: string, body: unknown, onError: (message: string) => void) => void;
const blank: Resource = { id: 0, name: '', kind: types[0], unit: '' };

function Modal({ title, close, children }: { title: string; close: () => void; children: React.ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const dialog = ref.current!;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  return <dialog ref={ref} aria-labelledby="title" onCancel={close}>
    <div className="bar"><h2 id="title">{title}</h2><button aria-label="Закрыть" onClick={close}><X /></button></div>
    {children}
  </dialog>;
}

function Usage({ visit, store, save, close }: { visit: Visit; store: Store; save: Save; close: () => void }) {
  const before = visit.rows;
  const [rows, setRows] = useState<Row[]>(before ?? []);
  const [reason, setReason] = useState('');
  const [error, setError] = useState('');
  const available = store.resources.filter(r => !r.archived || before?.some(row => row.id === r.id));
  const unused = available.find(r => !rows.some(row => row.id === r.id));
  function update(next: Row[]) { setRows(next); setError(''); }
  function change(index: number, patch: Partial<Row>) {
    update(rows.map((row, i) => i === index ? { ...row, ...patch } : row));
  }
  function submit() {
    if (new Set(rows.map(r => r.id)).size !== rows.length) return setError('Ресурс повторяется. Оставьте одну строку для каждого ресурса.');
    const invalid = rows.findIndex(r => !/^\d+([.,]\d+)?$/.test(r.amount) || !/[1-9]/.test(r.amount));
    if (invalid >= 0) return setError(`Строка ${invalid + 1}: введите количество больше нуля, например 2,5.`);
    if (before && !reason.trim()) return setError('Укажите причину исправления.');
    save(`/visits/${visit.id}/usage`, 'PUT', {
      revision: visit.revision, reason: reason.trim(),
      rows: rows.map(row => ({ ...row, amount: row.amount.replace(',', '.') })),
    }, setError);
  }
  return <Modal title={before ? 'Изменить расход' : 'Учесть расход'} close={close}>
    <div className="summary"><strong>№ {visit.id} · {visit.client}</strong><p>{visit.time} · {visit.service} · {visit.master}</p></div>
    <form onSubmit={e => { e.preventDefault(); submit(); }}>
      <h3>Ресурсы за весь визит</h3>
      {rows.map(({ id, amount }, i) => <div className="line" key={i}>
        <label>Ресурс<select value={id} onChange={e => change(i, { id: Number(e.target.value), amount: '' })}>
          {available.map(r => <option key={r.id} value={r.id}>{r.name}{r.archived && ' (архив)'}</option>)}
        </select></label>
        <label>Количество<span className="amount"><input inputMode="decimal" placeholder="0" value={amount} onChange={e => change(i, { amount: e.target.value })} /><span>{available.find(r => r.id === id)?.unit}</span></span></label>
        <button type="button" className="danger" aria-label={`Удалить строку ${i+1}`} onClick={() => update(rows.filter((_, n) => n !== i))}><Trash2 /></button>
      </div>)}
      {!rows.length && <p>Если ничего не использовали, сохраните визит без расхода.</p>}
      <button className="link" type="button" disabled={!unused} onClick={() => unused && update([...rows, { id: unused.id, amount: '' }])}><Plus />Добавить строку</button>
      {before && <label>Причина исправления<input placeholder="Что изменилось?" value={reason} onChange={e => { setReason(e.target.value); setError(''); }} /></label>}
      {error && <p role="alert">{error}</p>}
      <footer><button type="button" onClick={close}>Отмена</button><button className="primary"><Check />{rows.length ? 'Сохранить расход' : 'Сохранить без расхода'}</button></footer>
    </form>
  </Modal>;
}

function CatalogForm({ resource, store, save, close }: { resource: Resource; store: Store; save: Save; close: () => void }) {
  const [draft, setDraft] = useState(resource);
  const [error, setError] = useState('');
  const used = resource.used;
  function submit() {
    const name = draft.name.trim(), unit = draft.unit.trim();
    if (!name || !unit) return setError('Заполните название и единицу измерения.');
    if (store.resources.some(r => r.id !== draft.id && r.name.toLowerCase() === name.toLowerCase())) return setError('Такое название уже есть в справочнике.');
    save(draft.id ? `/resources/${draft.id}` : '/resources', draft.id ? 'PUT' : 'POST',
      { name, unit, kind: draft.kind, archived: !!draft.archived }, setError);
  }
  function remove() {
    if (!used && !confirm(`Удалить «${resource.name}»?`)) return;
    const { name, kind, unit, archived } = resource;
    save(`/resources/${resource.id}`, used ? 'PUT' : 'DELETE',
      used ? { name, kind, unit, archived: !archived } : undefined, setError);
  }
  return <Modal title={draft.id ? 'Изменить ресурс' : 'Новый ресурс'} close={close}>
    <form onSubmit={e => { e.preventDefault(); submit(); }}>
      <label>Название<input maxLength={70} value={draft.name} onChange={e => setDraft({ ...draft, name: e.target.value })} /></label>
      <div className="line"><label>Вид ресурса<select value={draft.kind} onChange={e => setDraft({ ...draft, kind: e.target.value })}>{types.map(t => <option key={t}>{t}</option>)}</select></label>
      <label>Единица<input maxLength={8} disabled={used} value={draft.unit} onChange={e => setDraft({ ...draft, unit: e.target.value })} /></label></div>
      {used && <p>После первого использования единицу менять нельзя. Архив сохраняет историю расхода.</p>}
      {error && <p role="alert">{error}</p>}
      <footer>{!!draft.id && <button className="danger" type="button" onClick={remove}>{used ? resource.archived ? 'Вернуть' : 'В архив' : 'Удалить'}</button>}<button type="button" onClick={close}>Отмена</button><button className="primary">Сохранить</button></footer>
    </form>
  </Modal>;
}

function Report({ first, last, close }: { first: string; last: string; close: () => void }) {
  const [from, setFrom] = useState(first);
  const [to, setTo] = useState(last);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const reversed = from > to && !!to;

  async function download() {
    setBusy(true);
    setError('');
    try {
      const response = await fetch(`/api/reports/usage.xlsx?${new URLSearchParams({ from, to })}`);
      if (!response.ok) {
        setError(response.status === 400 ? 'Проверьте даты периода.' : 'Сервер не смог создать отчёт.');
        return;
      }
      const link = document.createElement('a');
      link.href = URL.createObjectURL(await response.blob());
      link.download = `reservio-${from}-${to}.xlsx`;
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href), 1000);
      close();
    } catch {
      setError('Не удалось скачать отчёт. Проверьте соединение.');
    } finally {
      setBusy(false);
    }
  }

  return <Modal title="Расход ресурсов" close={close}>
    <form onSubmit={e => { e.preventDefault(); void download(); }}>
      <p>Все визиты за период, включая обе даты. Фильтры журнала не применяются.</p>
      <label>С<input type="date" required value={from} onChange={e => setFrom(e.target.value)} /></label>
      <label>По<input type="date" required value={to} onChange={e => setTo(e.target.value)} /></label>
      <div className="summary"><strong>Книга Excel · 2 листа</strong>
        <p>Расход по записям и итоги отдельно для каждого ресурса.</p></div>
      {reversed ? <p role="alert">Дата начала позже даты окончания.</p> : error && <p role="alert">{error}</p>}
      <footer><button type="button" onClick={close}>Отмена</button>
        <button className="primary" disabled={busy || reversed}><Download />{busy ? 'Формирование…' : 'Скачать XLSX'}</button>
      </footer>
    </form>
  </Modal>;
}

export default function Page() {
  const [store, setStore] = useState<Store>();
  const saving = useRef(false);
  const [catalog, setCatalog] = useState(false);
  const [query, setQuery] = useState('');
  const [pending, setPending] = useState(false);
  const [visit, setVisit] = useState<Visit>();
  const [resource, setResource] = useState<Resource>();
  const [report, setReport] = useState(false);
  const [notice, setNotice] = useState('');
  useEffect(() => {
    load().then(setStore).catch(() => setNotice('Сервер недоступен. Обновите страницу.'));
  }, []);
  function close() { setResource(undefined); setVisit(undefined); }
  const save: Save = async (path, method, body, onError) => {
    if (saving.current) return;
    saving.current = true;
    try {
      const response = await fetch(`/api${path}`, {
        method, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body),
      });
      if (!response.ok) {
        const problem = await response.json();
        onError(problem.detail || 'Не удалось сохранить данные. Проверьте поля.');
        return;
      }
      close();
      setStore(await load());
      setNotice(visit ? `Расход по записи № ${visit.id} сохранён` : 'Справочник обновлён');
    } catch {
      const message = 'Проверьте соединение и обновите журнал перед повторной отправкой.';
      onError(message);
      setNotice(message);
    } finally {
      saving.current = false;
    }
  };
  if (!store) return <main className="wrap">{notice || 'Загрузка журнала…'}</main>;
  const { visits } = store;
  const filter = query.trim().toLowerCase();
  const found = visits.filter(v => (!pending || !v.rows) && `${v.id} ${v.client} ${v.master}`.toLowerCase().includes(filter));
  const items = store.resources.filter(r => r.name.toLowerCase().includes(filter));
  const left = visits.filter(v => !v.rows).length;
  return <>
    <header><div className="wrap bar"><strong className="logo"><Layers />Reservio</strong><nav>
      {['Журнал визитов', 'Справочник'].map((name, i) => <button key={name} aria-pressed={catalog === !!i} onClick={() => { setCatalog(!!i); setQuery(''); setPending(false); setNotice(''); }}>{i ? <Boxes /> : <ClipboardList />}{name}</button>)}
    </nav><span className="demo">Демо · Барбершоп</span></div></header>
    <main className="wrap"><div className="bar"><div><small>УЧЁТ РЕСУРСОВ</small><h1>{catalog ? 'Справочник ресурсов' : 'Журнал визитов'}</h1></div>
      {catalog ? <button className="primary" onClick={() => setResource(blank)}><Plus />Новый ресурс</button> :
        <div className="bar">
          {visits.length > 0 && visits[0].date === visits.at(-1)?.date && <span className="date"><CalendarDays />{new Date(visits[0].date).toLocaleDateString('ru-RU', { dateStyle: 'long', timeZone: 'UTC' })}</span>}
          <button className="primary" onClick={() => setReport(true)}><FileSpreadsheet />Отчёт Excel</button>
        </div>}</div>
      <section><div className="bar tools"><label className="search"><Search /><input type="search" aria-label="Поиск" placeholder={catalog ? 'Найти ресурс' : 'Клиент, мастер или номер'} value={query} onChange={e => setQuery(e.target.value)} /></label>
        {!catalog && <div className="filters"><button aria-pressed={!pending} onClick={() => setPending(false)}>Все · {visits.length}</button><button aria-pressed={pending} onClick={() => setPending(true)}>Без отметки · {left}</button></div>}</div>
        {catalog ? items.map(r => <button key={r.id} className="row catalog" onClick={() => setResource(r)}><b>{r.name}</b><span>{r.kind}</span><span>{r.unit}</span><span>{r.archived ? 'В архиве' : 'Активен'}</span><Pencil /></button>) : found.map(v => {
          const rows = v.rows;
          return <button className="row" key={v.id} onClick={() => setVisit(v)}>
            <span><b>{v.time}</b><em>№ {v.id}</em></span><span><b>{v.client}</b><em>{v.service}</em></span><span className="master">{v.master}</span>
            <span className={'pill ' + (rows ? 'done' : '')}>{rows ? rows.length ? 'Учтено' : 'Без расхода' : 'Без отметки'}</span><span className="action">{rows ? 'Изменить' : 'Учесть'}<ChevronRight /></span>
          </button>;
        })}
        {!(catalog ? items : found).length && <p className="empty">Нет подходящих записей. Измените условия поиска.</p>}
      </section><div className="foot"><span role="status">{notice}</span>Reservio · PostgreSQL</div>
    </main>
    {report && <Report first={visits[0]?.date ?? ''} last={visits.at(-1)?.date ?? ''} close={() => setReport(false)} />}
    {visit && <Usage visit={visit} store={store} save={save} close={close} />}
    {resource && <CatalogForm resource={resource} store={store} save={save} close={close} />}
  </>;
}
