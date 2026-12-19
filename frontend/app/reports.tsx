import { useEffect, useState } from 'react';
import { Download, FileSpreadsheet } from 'lucide-react';
import { get, download, message, Period, Store, today } from './data';

type Deviation = {
  id: number; name: string; unit: string; norm: number | null; actual: number;
  delta: number | null; percent: number | null; withoutNorm: number; total: number;
};
const formats = {
  deviations: 'Отклонения от норм', materials: 'Расход материалов', resources: 'Справочник ресурсов', card: 'Карточка визита',
};
type Format = keyof typeof formats;
const quantity = new Intl.NumberFormat('ru', { maximumFractionDigits: 6 });
const signed = new Intl.NumberFormat('ru', { maximumFractionDigits: 6, signDisplay: 'exceptZero' });
const percentage = new Intl.NumberFormat('ru', { maximumFractionDigits: 2, signDisplay: 'exceptZero' });

export function Dates({ period, setPeriod, required = false }: {
  period: Period; setPeriod: (next: Period) => void; required?: boolean;
}) {
  return <div className="dates">
    <label>С<input type="date" required={required} value={period.from} onChange={e => setPeriod({ ...period, from: e.target.value })} /></label>
    <label>По<input type="date" required={required} value={period.to} onChange={e => setPeriod({ ...period, to: e.target.value })} /></label>
  </div>;
}

function Preview({ query }: { query: string }) {
  const [rows, setRows] = useState<Deviation[]>();
  const [error, setError] = useState('');
  useEffect(() => {
    const controller = new AbortController();
    get<Deviation[]>(`reports/deviations${query}`, controller.signal).then(setRows).catch(reason => {
      if (!controller.signal.aborted) setError(message(reason));
    });
    return () => controller.abort();
  }, [query]);
  if (error) return <p role="alert">{error}</p>;
  if (!rows?.length) return <p className="empty" role="status">{rows ? 'В этом периоде нет расхода' : 'Загружаем отчёт…'}</p>;
  return <section className="panel">
    <div className="pad"><h2>Отклонения от норм</h2><p>Факт сравнивается с нормой только для позиций с заданной нормой. Итог включает весь расход.</p></div>
    <div className="scroll" tabIndex={0} role="region" aria-label="Предпросмотр отчёта">
      <table className="numbers"><thead><tr>{['Ресурс', 'Ед.', 'Норма', 'Факт', 'Разница', 'Разница, %', 'Без нормы', 'Итого'].map(text => <th key={text}>{text}</th>)}</tr></thead>
        <tbody>{rows.map(row => <tr key={row.id}>
          <td><strong>{row.name}</strong></td><td>{row.unit}</td>
          <td>{row.norm == null ? '—' : quantity.format(row.norm)}</td>
          <td>{row.norm == null ? '—' : quantity.format(row.actual)}</td>
          <td className={(row.delta ?? 0) > 0 ? 'warn' : ''}>{row.delta == null ? '—' : signed.format(row.delta)}</td>
          <td>{row.percent == null ? '—' : percentage.format(row.percent)}</td>
          <td>{quantity.format(row.withoutNorm)}</td><td><strong>{quantity.format(row.total)}</strong></td>
        </tr>)}</tbody>
      </table>
    </div>
  </section>;
}

export function Reports({ store }: { store: Store }) {
  const { visits } = store;
  const [format, setFormat] = useState<Format>('deviations');
  const [period, setPeriod] = useState({ from: visits.at(-1)?.date ?? today(), to: visits[0]?.date ?? today() });
  const [id, setId] = useState(visits[0]?.id);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const dated = format === 'deviations' || format === 'materials';
  const query = dated ? `?from=${period.from}&to=${period.to}` : '';
  const invalid = dated && (!period.from || !period.to || period.from > period.to);
  const path = format === 'card' ? `visits/${id}/card.xlsx` : `reports/${format}.xlsx${query}`;
  async function save() {
    setBusy(true);
    setError('');
    try {
      await download(path, `${formats[format]}${dated ? ` ${period.from} — ${period.to}` : ''}`);
    } catch (reason) {
      setError(message(reason));
    } finally { setBusy(false); }
  }
  return <>
    <section className="panel pad">
      <div className="filters">
        <label>Отчёт<select value={format} onChange={e => { setFormat(e.target.value as Format); setError(''); }}>
          {Object.entries(formats).map(([key, text]) => <option value={key} key={key}>{text}</option>)}
        </select></label>
        {dated && <Dates period={period} setPeriod={setPeriod} required />}
        {format === 'card' && <label>Визит<select value={id} onChange={e => setId(Number(e.target.value))}>
          {visits.map(v => <option key={v.id} value={v.id}>{v.date.split('-').reverse().join('.')} · {v.name} №{v.id}</option>)}
        </select></label>}
        <button className="primary" disabled={busy || invalid || (format === 'card' && !id)} onClick={save}><Download />{busy ? 'Выгрузка…' : 'Скачать XLSX'}</button>
      </div>
      {invalid && <p role="alert">Укажите обе даты. Начало периода не может быть позже окончания.</p>}
      {error && <p role="alert">{error}</p>}
      <p className="hint"><FileSpreadsheet />{({
        resources: 'Все ресурсы предприятия, включая архивные.',
        deviations: 'В файле Excel также доступна детализация по визитам с причинами перерасхода.',
        materials: 'Количество израсходованных материалов и число визитов за период включительно.',
        card: id ? 'Нормы, фактический расход, отклонения и комментарий к визиту.' : 'Сначала создайте визит.',
      })[format]}</p>
    </section>
    {format === 'deviations' && !invalid && <Preview key={query} query={query} />}
  </>;
}
