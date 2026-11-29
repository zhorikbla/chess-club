import { useCallback, useEffect, useState } from 'react';
import { Search } from 'lucide-react';
import { apiRequest, formatApiError, queryString } from '../api';
import { EmptyState, ErrorBox, Field, Loading, PageHeading, Pager, formatDate } from '../ui';

export default function AuditPage() {
  const [page, setPage] = useState(null);
  const [pageNumber, setPageNumber] = useState(0);
  const [filters, setFilters] = useState({ eventType: '', entityType: '', search: '' });
  const [applied, setApplied] = useState(filters);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async (index = pageNumber) => {
    setLoading(true);
    try {
      const query = queryString({ page: index, size: 25, sort: 'occurredAt,desc', ...applied });
      setPage(await apiRequest(`/admin/audit?${query}`));
      setError('');
    } catch (requestError) { setError(formatApiError(requestError)); }
    finally { setLoading(false); }
  }, [applied, pageNumber]);
  useEffect(() => { load(pageNumber); }, [load, pageNumber]);

  function apply(event) { event.preventDefault(); setApplied({ ...filters }); setPageNumber(0); }

  return <>
    <PageHeading eyebrow="КОНТРОЛЬ ДОСТУПА" title="Журнал аудита" subtitle="Входы в систему и важные изменения данных." />
    <form className="toolbar-card audit-filters" onSubmit={apply}>
      <Field label="Поиск"><div className="input-icon"><Search size={16} /><input placeholder="Пользователь, UUID или описание" value={filters.search} onChange={(e) => setFilters({ ...filters, search: e.target.value })} /></div></Field>
      <Field label="Тип события"><input placeholder="Например, LOGIN_SUCCEEDED" value={filters.eventType} onChange={(e) => setFilters({ ...filters, eventType: e.target.value })} /></Field>
      <Field label="Тип сущности"><input placeholder="USER, REGISTRATION" value={filters.entityType} onChange={(e) => setFilters({ ...filters, entityType: e.target.value })} /></Field>
      <button className="button button-primary" type="submit"><Search size={15} /> Найти</button>
    </form>
    {error && <ErrorBox error={error} onRetry={load} />}
    {loading ? <Loading label="Загружаем журнал…" /> : !page?.content?.length ? <EmptyState title="Событий пока нет" /> : <div className="table-card"><div className="table-scroll"><table className="data-table"><thead><tr><th>Время</th><th>Событие</th><th>Пользователь</th><th>Объект</th><th>Описание</th><th>Correlation ID</th></tr></thead><tbody>{page.content.map((event) => <tr key={event.id}>
      <td className="nowrap">{formatDate(event.occurredAt, true)}</td>
      <td><span className="event-type">{event.eventType}</span></td>
      <td><div className="primary-cell">{event.actorName || 'Система'}</div><span className="cell-sub">{event.actorEmail || '—'}</span></td>
      <td><div className="primary-cell">{event.entityType}</div><span className="cell-sub mono">{event.entityId || '—'}</span></td>
      <td className="description-cell">{event.description || '—'}</td>
      <td className="mono correlation-cell">{event.correlationId}</td>
    </tr>)}</tbody></table></div><Pager page={page} onPageChange={setPageNumber} /></div>}
  </>;
}
