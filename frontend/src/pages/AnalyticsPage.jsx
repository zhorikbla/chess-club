import { useCallback, useEffect, useState } from 'react';
import { Archive, BarChart3, CheckCircle2, CircleDot, Hash, TrendingUp, UsersRound } from 'lucide-react';
import { apiRequest, formatApiError } from '../api';
import { EmptyState, ErrorBox, Loading, PageHeading, StatCard, statusLabel } from '../ui';

function GroupList({ title, rows, total, label = (row) => row.name }) {
  const max = Math.max(1, ...rows.map((row) => row.count));
  return <section className="analytics-card"><div className="section-title"><h2>{title}</h2><span className="muted">{total} всего</span></div>
    {rows.length === 0 ? <EmptyState title="Данных пока нет" /> : <div className="group-list">{rows.map((row, index) => <div className="group-row" key={`${row.name}-${index}`}><div className="group-label"><span>{label(row)}</span><strong>{row.count}</strong></div><div className="bar-track"><span style={{ width: `${Math.max(row.count ? 4 : 0, row.count / max * 100)}%` }} /></div></div>)}</div>}
  </section>;
}

export default function AnalyticsPage() {
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const load = useCallback(async () => {
    setLoading(true);
    try { setSummary(await apiRequest('/analytics/summary')); setError(''); }
    catch (requestError) { setError(formatApiError(requestError)); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { load(); }, [load]);

  return <>
    <PageHeading eyebrow="СВОДКА КЛУБА" title="Аналитика" subtitle="Заявки по статусам, турнирам и рейтинговым условиям." />
    {error && <ErrorBox error={error} onRetry={load} />}
    {loading ? <Loading label="Собираем статистику…" /> : summary && <>
      <div className="stats-grid">
        <StatCard label="Всего заявок" value={summary.total} detail="За всё время" icon={Hash} />
        <StatCard label="Активные" value={summary.active} detail="Не в архиве" icon={CircleDot} />
        <StatCard label="В архиве" value={summary.archived} detail="Завершённые записи" icon={Archive} />
        <StatCard label="Подходят по рейтингу" value={summary.ratingEligible} detail="В рамках условий турнира" icon={CheckCircle2} />
        <StatCard label="Средний рейтинг" value={summary.averagePlayerRating == null ? '—' : Math.round(summary.averagePlayerRating)} detail="По активным заявкам" icon={TrendingUp} />
      </div>
      <div className="analytics-grid">
        <GroupList title="Заявки по турнирам" rows={summary.byTournament || []} total={summary.total} label={(row) => row.title} />
        <GroupList title="По статусам" rows={summary.byStatus || []} total={summary.total} label={(row) => statusLabel(row.name)} />
        <GroupList title="Рейтинговый допуск" rows={summary.byRatingEligibility || []} total={summary.total} label={(row) => row.name === 'true' ? 'Подходят' : 'Не подходят'} />
      </div>
    </>}
  </>;
}
