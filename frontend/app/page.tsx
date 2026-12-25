'use client';

import { useCallback, useEffect, useState } from 'react';
import { ArrowRight, Boxes, Building2, ClipboardList, Download, FileSpreadsheet, Layers, LogOut, Pencil, Plus, Search, Settings, X } from 'lucide-react';
import { Account, download, exceeds, get, load, message, mutate, Session, Store, types } from './data';
import { Edit, Editor } from './editor';
import { Dates, Reports } from './reports';

const sections = {
  visits: { title: 'Визиты', action: 'Новый визит', icon: ClipboardList },
  templates: { title: 'Шаблоны', action: 'Новый шаблон', icon: Layers },
  resources: { title: 'Ресурсы', action: 'Новый ресурс', icon: Boxes },
  reports: { title: 'Отчёты', action: '', icon: FileSpreadsheet },
};
type Section = keyof typeof sections;
const brand = <div className="brand"><Layers />Reservio</div>;

function Login({ csrf, refresh }: { csrf: string; refresh: () => void }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  async function login(form: FormData) {
    if (busy) return;
    setBusy(true);
    setError('');
    const credentials = new URLSearchParams({ username: String(form.get('username')).trim(), password: String(form.get('password')) });
    try {
      await mutate(csrf, 'login', 'POST', credentials);
      refresh();
    } catch (reason) {
      setError(message(reason));
      setBusy(false);
    }
  }
  return <main className="login">
    <div className="intro">{brand}<div><h1>Учёт расхода<br />ресурсов</h1><p>Визиты, нормы и отчёты предприятия</p></div></div>
    <form onSubmit={e => { e.preventDefault(); login(new FormData(e.currentTarget)); }}>
      <h2>Вход в систему</h2>
      <label>Логин<input autoFocus autoComplete="username" name="username" required /></label>
      <label>Пароль<input type="password" autoComplete="current-password" name="password" required /></label>
      {error && <p role="alert">{error}</p>}
      <button className="primary" disabled={busy}>{busy ? 'Вход…' : 'Войти'}<ArrowRight /></button>
      <small>Демонстрационные логины: <b>barber</b> и <b>clinic</b></small>
    </form>
  </main>;
}

const allDates = { from: '', to: '' };
function Records({ section, store, open }: { section: keyof Store; store: Store; open: (edit: Edit) => void }) {
  const [query, setQuery] = useState('');
  const [resource, setResource] = useState('');
  const [kind, setKind] = useState('');
  const [status, setStatus] = useState('');
  const [period, setPeriod] = useState(allDates);
  const [error, setError] = useState('');
  const visits = section === 'visits';
  const catalog = section === 'resources';
  const needle = query.trim().toLowerCase();
  const resources = new Map(store.resources.map(r => [r.id, r]));
  const templates = new Map(store.templates.map(t => [t.id, t.name]));
  const invalid = period.to && period.from > period.to;
  const records = store[section].filter(item => {
    if (!item.name.toLowerCase().includes(needle) &&
        !(visits && String(item.id) === needle.replace(/^№\s*/, ''))) return false;
    if ('archived' in item && status && item.archived !== (status === 'archive')) return false;
    if ('kind' in item) return !kind || item.kind === kind;
    if (resource && !item.rows.some(row => row.id === Number(resource))) return false;
    return !('date' in item) || (item.date >= period.from && (!period.to || item.date <= period.to));
  });
  const headings = visits ? ['Дата', 'Визит', 'Расход', 'Состояние'] : catalog ? ['Ресурс', 'Вид', 'Единица', 'Статус'] : ['Шаблон', 'Нормы на визит', 'Статус'];
  return <section className="panel">
    <div className="filters pad">
      <label className="search">Поиск<div><Search /><input type="search" value={query} onChange={e => setQuery(e.target.value)} placeholder={visits ? 'Название или номер' : 'По названию'} /></div></label>
      {catalog ? <label>Вид<select value={kind} onChange={e => setKind(e.target.value)}><option value="">Все виды</option>{types.map(t => <option key={t}>{t}</option>)}</select></label>
        : <label>Ресурс<select value={resource} onChange={e => setResource(e.target.value)}><option value="">Все ресурсы</option>{store.resources.map(r => <option key={r.id} value={r.id}>{r.name}, {r.unit}</option>)}</select></label>}
      {visits ? <Dates period={period} setPeriod={setPeriod} /> : <label>Статус<select value={status} onChange={e => setStatus(e.target.value)}>
        <option value="">Все статусы</option><option value="active">Активные</option><option value="archive">В архиве</option>
      </select></label>}
      <button className="icon" title="Сбросить фильтры" aria-label="Сбросить фильтры" disabled={!query && !kind && !resource && !status && !period.from && !period.to} onClick={() => {
        setQuery(''); setResource(''); setKind(''); setStatus(''); setPeriod(allDates);
      }}><X /></button>
    </div>
    {error && <p role="alert">{error}</p>}
    {invalid ? <p role="alert">Дата начала позже даты окончания</p> : !records.length ? <p className="empty">{store[section].length ? 'По заданным условиям ничего не найдено' : 'Здесь пока нет записей'}</p> : <>
      <table className="records"><thead><tr>{headings.map(text => <th key={text}>{text}</th>)}<th aria-label="Действия" /></tr></thead>
        <tbody>{records.map(item => {
          const edit: Edit = 'date' in item ? { kind: 'visits', item } : 'kind' in item ? { kind: 'resources', item } : { kind: 'templates', item };
          const excess = 'date' in item && item.rows.some(row => exceeds(row.amount, row.norm));
          return <tr key={item.id}>
            {'date' in item && <td className="date">{item.date.split('-').reverse().join('.')}<small>№ {item.id}</small></td>}
            <td><button className="link" onClick={() => open(edit)}>{item.name}</button>
              {'date' in item && <small>{item.templateId ? templates.get(item.templateId) : 'Без шаблона'}</small>}
            </td>
            {'kind' in item ? <><td>{item.kind}</td><td>{item.unit}</td></> : <td className="summary">
              {item.rows.length ? item.rows.map(row => {
                const r = resources.get(row.id)!;
                return <div key={row.id}><span>{r.name}</span><b>{row.amount.replace('.', ',')} {r.unit}</b></div>;
              }) : 'Без расхода'}
            </td>}
            <td>{'archived' in item ? <span className={item.archived ? 'tag' : 'tag good'}>{item.archived ? 'В архиве' : 'Активен'}</span>
              : <><span className={excess ? 'tag warn' : item.templateId ? 'tag good' : 'tag'}>{excess ? 'Перерасход' : item.templateId ? 'В пределах норм' : item.rows.length ? 'Без норм' : 'Без расхода'}</span>
                {item.comment && <small>{item.comment}</small>}</>}
            </td>
            <td><div className="actions">{'date' in item && <button className="icon" title="Карточка визита XLSX" aria-label={`Скачать карточку: ${item.name}`} onClick={() => {
              setError(''); download(`visits/${item.id}/card.xlsx`, `Визит №${item.id}`).catch(reason => setError(message(reason)));
            }}><Download /></button>}
              <button className="icon" title="Изменить" aria-label={`Изменить: ${item.name}`} onClick={() => open(edit)}><Pencil /></button>
            </div></td>
          </tr>;
        })}</tbody>
      </table>
      <small className="count">Показано: {records.length} из {store[section].length}</small>
    </>}
  </section>;
}

function Workspace({ account, csrf, refresh }: { account: Account; csrf: string; refresh: () => void }) {
  const [section, setSection] = useState<Section>('visits');
  const [edit, setEdit] = useState<Edit>();
  const [store, setStore] = useState<Store>();
  const [enterprise, setEnterprise] = useState(account.enterprise);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [revision, setRevision] = useState(0);
  const [leaving, setLeaving] = useState(false);
  useEffect(() => {
    const controller = new AbortController();
    const signal = controller.signal;
    Promise.all([load(signal), revision ? get<Session>('session', signal) : null]).then(([data, session]) => {
      if (signal.aborted) return;
      if (session && session.account?.enterprise.id !== account.enterprise.id) return refresh();
      if (session?.account) setEnterprise(session.account.enterprise);
      setStore(data);
    }).catch(reason => { if (!signal.aborted) setError(message(reason)); });
    return () => controller.abort();
  }, [revision, account, refresh]);
  useEffect(() => {
    if (!notice) return;
    const timer = setTimeout(() => setNotice(''), 3500);
    return () => clearTimeout(timer);
  }, [notice]);
  async function logout() {
    setLeaving(true);
    try {
      await mutate(csrf, 'logout', 'POST');
      refresh();
    } catch (reason) {
      setLeaving(false);
      setError(message(reason));
    }
  }
  return <div className="workspace">
    <aside>{brand}
      <nav aria-label="Разделы">{(Object.keys(sections) as Section[]).map(key => {
        const { icon: Icon, title } = sections[key];
        return <button key={key} aria-current={section === key ? 'page' : undefined} onClick={() => setSection(key)}><Icon />{title}</button>;
      })}</nav>
      <div className="account"><div><strong>{account.fullName}</strong><small>{account.login}</small></div>
        <button className="icon" disabled={leaving} title="Выйти" aria-label="Выйти" onClick={logout}><LogOut /></button>
      </div>
    </aside>
    <main>
      <header className="company"><Building2 /><div><strong>{enterprise.name}</strong><small>{enterprise.address}</small></div>
        <button className="icon" disabled={!store} title="Настройки предприятия" aria-label="Настройки предприятия" onClick={() => setEdit({ kind: 'enterprise', item: enterprise })}><Settings /></button>
      </header>
      <div className="content">
        <div className="spread heading"><h1>{sections[section].title}</h1>
          {section !== 'reports' && <button className="primary" disabled={!store} onClick={() => setEdit({ kind: section })}><Plus />{sections[section].action}</button>}
        </div>
        {notice && <p role="status" className="notice">{notice}</p>}
        {error && <div role="alert">{error} <button onClick={() => { setError(''); setRevision(n => n + 1); }}>Обновить</button></div>}
        {store ? section === 'reports' ? <Reports store={store} /> : <Records key={section} section={section} store={store} open={setEdit} />
          : !error && <p role="status">Загрузка…</p>}
      </div>
    </main>
    {edit && store && <Editor edit={edit} store={store} csrf={csrf} close={() => setEdit(undefined)} saved={removed => {
      setEdit(undefined); setStore(undefined); setError(''); setRevision(n => n + 1);
      setNotice(removed ? 'Запись удалена' : 'Изменения сохранены');
    }} />}
  </div>;
}

export default function Page() {
  const [session, setSession] = useState<Session>();
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  const refresh = useCallback(() => {
    setSession(undefined);
    setError('');
    setRevision(n => n + 1);
  }, []);
  function accountChanged() {
    const channel = new BroadcastChannel('reservio-session');
    channel.postMessage('changed');
    channel.close();
    refresh();
  }
  useEffect(() => {
    const controller = new AbortController();
    const channel = new BroadcastChannel('reservio-session');
    channel.onmessage = refresh;
    window.addEventListener('session-expired', refresh);
    get<Session>('session', controller.signal).then(setSession).catch(reason => {
      if (!controller.signal.aborted) setError(message(reason));
    });
    return () => {
      channel.close();
      window.removeEventListener('session-expired', refresh);
      controller.abort();
    };
  }, [revision, refresh]);
  if (!session) return <main className="empty">{error ? <div role="alert">{error} <button onClick={refresh}>Повторить</button></div> : 'Загрузка…'}</main>;
  return session.account ? <Workspace account={session.account} csrf={session.csrf} refresh={accountChanged} /> : <Login csrf={session.csrf} refresh={accountChanged} />;
}
