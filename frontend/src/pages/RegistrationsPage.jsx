import { useCallback, useEffect, useState } from 'react';
import { Archive, Check, Download, FileUp, MessageSquareText, Pencil, RotateCcw, Search, Trash2, Users, X } from 'lucide-react';
import { apiRequest, formatApiError, jsonRequest, queryString } from '../api';
import { Button, EmptyState, ErrorBox, Field, Loading, Modal, PageHeading, Pager, StatusBadge, formatDate, statusLabel } from '../ui';

const STATUSES = ['PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED'];

function allowedStatuses(status) {
  if (status === 'PENDING') return ['PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED'];
  if (status === 'CONFIRMED') return ['CONFIRMED', 'CANCELLED'];
  return [status];
}

function buildRegistrationQuery(filters, page, viewer) {
  return queryString({
    page,
    size: 20,
    sort: 'registeredAt,desc',
    status: filters.status,
    search: filters.search,
    tag: filters.tag,
    tournamentId: filters.tournamentId,
    ratingEligible: filters.ratingEligible,
    minRating: filters.minRating,
    maxRating: filters.maxRating,
    archived: viewer ? undefined : filters.archived,
    includeArchived: viewer ? filters.includeArchived : undefined,
  });
}

export default function RegistrationsPage({ user, setNotice }) {
  const staff = user.accessRoles.includes('EDITOR') || user.accessRoles.includes('ADMIN');
  const isAdmin = user.accessRoles.includes('ADMIN');
  const [filters, setFilters] = useState({ status: '', search: '', tag: '', tournamentId: '', ratingEligible: '', archived: '', includeArchived: false, minRating: '', maxRating: '' });
  const [applied, setApplied] = useState(filters);
  const [pageNumber, setPageNumber] = useState(0);
  const [page, setPage] = useState(null);
  const [tournaments, setTournaments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selection, setSelection] = useState(new Set());
  const [editing, setEditing] = useState(null);
  const [nextStatus, setNextStatus] = useState('');
  const [busy, setBusy] = useState(false);
  const [bulkOpen, setBulkOpen] = useState(false);
  const [bulkAction, setBulkAction] = useState('CHANGE_STATUS');
  const [bulkStatus, setBulkStatus] = useState('CONFIRMED');
  const [bulkTag, setBulkTag] = useState('');
  const [csvOpen, setCsvOpen] = useState(false);
  const [csvFile, setCsvFile] = useState(null);
  const [csvMode, setCsvMode] = useState('NEW_ONLY');
  const [csvPreview, setCsvPreview] = useState(null);
  const [notesFor, setNotesFor] = useState(null);

  const load = useCallback(async (pageIndex = pageNumber) => {
    setLoading(true);
    setError('');
    setSelection(new Set());
    try {
      const route = staff ? '/registrations' : '/registrations/mine';
      const data = await apiRequest(`${route}?${buildRegistrationQuery(applied, pageIndex, !staff)}`);
      setPage(data);
    } catch (requestError) {
      setError(formatApiError(requestError));
    } finally {
      setLoading(false);
    }
  }, [applied, pageNumber, staff]);

  useEffect(() => { load(pageNumber); }, [load, pageNumber]);
  useEffect(() => {
    apiRequest('/references?page=0&size=100&sort=startDate,asc')
      .then((data) => setTournaments(data.content || []))
      .catch(() => {});
  }, []);

  function updateFilter(name, value) {
    setFilters((current) => ({ ...current, [name]: value }));
  }

  function applyFilters(event) {
    event.preventDefault();
    setApplied({ ...filters });
    setPageNumber(0);
  }

  function toggleSelected(id) {
    setSelection((current) => {
      const next = new Set(current);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });
  }

  function toggleAll() {
    const rows = page?.content || [];
    const allOnPageSelected = rows.length > 0 && rows.every((row) => selection.has(row.id));
    setSelection((current) => {
      const next = new Set(current);
      rows.forEach((row) => allOnPageSelected ? next.delete(row.id) : next.add(row.id));
      return next;
    });
  }

  async function changeStatus() {
    setBusy(true);
    try {
      await apiRequest(`/registrations/${editing.id}/status`, jsonRequest('PATCH', { status: nextStatus }));
      setNotice({ message: 'Статус заявки изменён.' });
      setEditing(null);
      load();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    } finally {
      setBusy(false);
    }
  }

  async function archive(row) {
    if (!window.confirm(`Переместить заявку ${row.code} в архив?`)) return;
    try {
      await apiRequest(`/registrations/${row.id}`, { method: 'DELETE' });
      setNotice({ message: 'Заявка перемещена в архив.' });
      load();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  async function restore(row) {
    try {
      await apiRequest(`/registrations/${row.id}/restore`, { method: 'POST' });
      setNotice({ message: 'Заявка восстановлена.' });
      load();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  async function permanentlyDelete(row) {
    if (!window.confirm(`Удалить заявку ${row.code} без возможности восстановления?`)) return;
    try {
      await apiRequest(`/registrations/${row.id}/permanent`, { method: 'DELETE' });
      setNotice({ message: 'Заявка окончательно удалена.' });
      load();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  async function performBulk() {
    const request = { registrationIds: [...selection], action: bulkAction };
    if (bulkAction === 'CHANGE_STATUS') request.status = bulkStatus;
    if (bulkAction === 'ADD_TAG' || bulkAction === 'REMOVE_TAG') request.tag = bulkTag;
    setBusy(true);
    try {
      const result = await apiRequest('/registrations/bulk', jsonRequest('POST', request));
      const failures = (result.results || []).filter((item) => !item.success);
      setNotice({ type: failures.length ? 'error' : 'success', message: `Выполнено: ${result.successCount}; с ошибкой: ${result.failureCount}${failures[0] ? ` — ${failures[0].message}` : ''}` });
      setBulkOpen(false);
      load();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    } finally {
      setBusy(false);
    }
  }

  async function exportCsv() {
    try {
      const params = queryString({
        status: applied.status, search: applied.search, tag: applied.tag,
        tournamentId: applied.tournamentId, ratingEligible: applied.ratingEligible,
        minRating: applied.minRating, maxRating: applied.maxRating,
        archived: applied.archived,
      });
      const csv = await apiRequest(`/registrations/export${params ? `?${params}` : ''}`);
      const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'registrations.csv';
      link.click();
      URL.revokeObjectURL(url);
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  async function previewCsv(event) {
    event.preventDefault();
    if (!csvFile) return;
    const form = new FormData();
    form.append('file', csvFile);
    form.append('mode', csvMode);
    setBusy(true);
    try {
      setCsvPreview(await apiRequest('/registrations/import/preview', { method: 'POST', body: form }));
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    } finally {
      setBusy(false);
    }
  }

  async function applyCsv() {
    if (!csvFile || !csvPreview?.validRows) return;
    const form = new FormData();
    form.append('file', csvFile);
    form.append('mode', csvMode);
    setBusy(true);
    try {
      const result = await apiRequest('/registrations/import/apply', { method: 'POST', body: form });
      setNotice({ message: `Импорт завершён: добавлено ${result.created}, обновлено ${result.updated}, пропущено ${result.skipped}.` });
      setCsvOpen(false);
      setCsvPreview(null);
      setCsvFile(null);
      load();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    } finally {
      setBusy(false);
    }
  }

  const pageRows = page?.content || [];
  const title = staff ? 'Заявки' : 'Мои заявки';
  const availableStatuses = editing ? allowedStatuses(editing.status) : STATUSES;

  return (
    <>
      <PageHeading
        eyebrow={staff ? 'УПРАВЛЕНИЕ КЛУБОМ' : 'ЛИЧНЫЙ КАБИНЕТ'}
        title={title}
        subtitle={staff ? 'Поиск, проверка и обработка заявок участников.' : 'Ваши заявки на турниры и их текущий статус.'}
        actions={staff && <>
          <Button onClick={exportCsv}><Download size={16} /> Экспорт CSV</Button>
          <Button onClick={() => { setCsvOpen(true); setCsvPreview(null); }}><FileUp size={16} /> Импорт CSV</Button>
        </>}
      />

      <form className="filter-panel" onSubmit={applyFilters}>
        <div className="filter-grid">
          <Field label="Поиск"><div className="input-icon"><Search size={16} /><input value={filters.search} onChange={(e) => updateFilter('search', e.target.value)} placeholder="Игрок, турнир или код" /></div></Field>
          <Field label="Статус"><select value={filters.status} onChange={(e) => updateFilter('status', e.target.value)}><option value="">Все статусы</option>{STATUSES.map((status) => <option key={status} value={status}>{statusLabel(status)}</option>)}</select></Field>
          <Field label="Турнир"><select value={filters.tournamentId} onChange={(e) => updateFilter('tournamentId', e.target.value)}><option value="">Все турниры</option>{tournaments.map((tournament) => <option key={tournament.id} value={tournament.id}>{tournament.title}</option>)}</select></Field>
          <Field label="Тег"><input value={filters.tag} onChange={(e) => updateFilter('tag', e.target.value)} placeholder="например, новичок" /></Field>
          <Field label="Рейтинг от"><input type="number" min="0" max="3500" value={filters.minRating} onChange={(e) => updateFilter('minRating', e.target.value)} placeholder="0" /></Field>
          <Field label="Рейтинг до"><input type="number" min="0" max="3500" value={filters.maxRating} onChange={(e) => updateFilter('maxRating', e.target.value)} placeholder="3500" /></Field>
          <Field label="Допуск по рейтингу"><select value={filters.ratingEligible} onChange={(e) => updateFilter('ratingEligible', e.target.value)}><option value="">Любой</option><option value="true">Подходит</option><option value="false">Не подходит</option></select></Field>
          {staff
            ? <Field label="Архив"><select value={filters.archived} onChange={(e) => updateFilter('archived', e.target.value)}><option value="">Активные и архив</option><option value="false">Активные</option><option value="true">Архив</option></select></Field>
            : <Field label="История"><select value={filters.includeArchived ? 'true' : 'false'} onChange={(e) => updateFilter('includeArchived', e.target.value === 'true')}><option value="false">Текущие</option><option value="true">Включить архив</option></select></Field>}
        </div>
        <div className="filter-footer"><span className="muted">Фильтры обрабатываются сервером.</span><Button variant="primary" type="submit"><Search size={15} /> Найти</Button></div>
      </form>

      {staff && selection.size > 0 && <div className="bulk-bar"><div><strong>{selection.size}</strong> выбрано</div><Button onClick={() => setBulkOpen(true)}>Массовая операция</Button><button className="text-button" onClick={() => setSelection(new Set())}>Снять выбор</button></div>}
      {error && <ErrorBox error={error} onRetry={() => load()} />}
      {loading ? <Loading label="Загружаем заявки…" /> : pageRows.length === 0 ? <EmptyState title="Заявок пока нет">Измените фильтры или подайте заявку на открытый турнир.</EmptyState> : (
        <>
          <div className="table-card">
            <div className="table-scroll"><table className="data-table">
              <thead><tr>
                {staff && <th className="check-col"><input type="checkbox" aria-label="Выбрать все" checked={pageRows.length > 0 && pageRows.every((row) => selection.has(row.id))} onChange={toggleAll} /></th>}
                <th>Код / игрок</th><th>Рейтинг</th><th>Турнир</th><th>Статус</th><th>Подана</th><th>Допуск</th>{staff && <th className="actions-col">Действия</th>}
              </tr></thead>
              <tbody>{pageRows.map((row) => {
                const canArchive = ['REJECTED', 'CANCELLED'].includes(row.status);
                return <tr key={row.id}>
                  {staff && <td><input type="checkbox" checked={selection.has(row.id)} onChange={() => toggleSelected(row.id)} aria-label={`Выбрать ${row.code}`} /></td>}
                  <td><div className="primary-cell">{row.playerName}</div><span className="cell-sub">{row.code}</span></td>
                  <td className="rating-cell">{row.playerRating ?? '—'}</td>
                  <td><div className="primary-cell">{row.tournamentTitle}</div>{row.tags?.length > 0 && <div className="tag-list">{row.tags.map((tag) => <span className="tag" key={tag}>{tag}</span>)}</div>}</td>
                  <td><StatusBadge value={row.status} /></td>
                  <td className="nowrap">{formatDate(row.registeredAt, true)}</td>
                  <td><span className={`eligibility ${row.ratingEligible ? 'is-eligible' : 'not-eligible'}`}>{row.ratingEligible ? 'Подходит' : 'Не подходит'}</span></td>
                  {staff && <td><div className="row-actions">
                    <button className="icon-button" title="Заметки" onClick={() => setNotesFor(row)}><MessageSquareText size={16} /></button>
                    {!row.archived && <button className="icon-button" title="Изменить статус" onClick={() => { setEditing(row); setNextStatus(row.status); }}><Pencil size={16} /></button>}
                    {row.archived
                      ? <button className="icon-button" title="Восстановить" onClick={() => restore(row)}><RotateCcw size={16} /></button>
                      : <button className="icon-button" title={canArchive ? 'В архив' : 'Сначала отмените или отклоните заявку'} disabled={!canArchive} onClick={() => archive(row)}><Archive size={16} /></button>}
                    {isAdmin && row.archived && <button className="icon-button icon-danger" title="Удалить навсегда" onClick={() => permanentlyDelete(row)}><Trash2 size={16} /></button>}
                  </div></td>}
                </tr>;
              })}</tbody>
            </table></div>
            <Pager page={page} onPageChange={setPageNumber} />
          </div>
          {!staff && <div className="helper-note"><Users size={16} /> Чтобы записаться на турнир, откройте раздел «Турниры».</div>}
        </>
      )}

      {editing && <Modal title={`Статус заявки ${editing.code}`} description={`${editing.playerName} · ${editing.tournamentTitle}`} onClose={() => setEditing(null)}>
        <div className="form-stack"><Field label="Новый статус"><select value={nextStatus} onChange={(e) => setNextStatus(e.target.value)}>{availableStatuses.map((status) => <option value={status} key={status}>{statusLabel(status)}</option>)}</select></Field><div className="modal-actions"><Button onClick={() => setEditing(null)}>Отмена</Button><Button variant="primary" disabled={busy || nextStatus === editing.status} onClick={changeStatus}><Check size={15} /> Сохранить</Button></div></div>
      </Modal>}

      {bulkOpen && <Modal title="Массовая операция" description={`Выбрано заявок: ${selection.size}`} onClose={() => setBulkOpen(false)}>
        <div className="form-stack">
          <Field label="Действие"><select value={bulkAction} onChange={(e) => setBulkAction(e.target.value)}><option value="CHANGE_STATUS">Изменить статус</option><option value="ARCHIVE">Переместить в архив</option><option value="RESTORE">Восстановить из архива</option><option value="ADD_TAG">Добавить тег</option><option value="REMOVE_TAG">Удалить тег</option></select></Field>
          {bulkAction === 'CHANGE_STATUS' && <Field label="Статус"><select value={bulkStatus} onChange={(e) => setBulkStatus(e.target.value)}>{STATUSES.map((status) => <option value={status} key={status}>{statusLabel(status)}</option>)}</select></Field>}
          {(bulkAction === 'ADD_TAG' || bulkAction === 'REMOVE_TAG') && <Field label="Тег"><input maxLength={40} value={bulkTag} onChange={(e) => setBulkTag(e.target.value)} placeholder="Например, новичок" /></Field>}
          <p className="field-hint">По каждой заявке сервер вернёт отдельный результат. Несовместимые операции будут отмечены ошибкой.</p>
          <div className="modal-actions"><Button onClick={() => setBulkOpen(false)}>Отмена</Button><Button variant="primary" disabled={busy || ((bulkAction === 'ADD_TAG' || bulkAction === 'REMOVE_TAG') && !bulkTag.trim())} onClick={performBulk}>Выполнить</Button></div>
        </div>
      </Modal>}

      {csvOpen && <Modal wide title="Импорт заявок из CSV" description="Сначала проверьте строки, затем отдельным действием примените корректные." onClose={() => setCsvOpen(false)}>
        <form className="form-stack" onSubmit={previewCsv}>
          <Field label="CSV-файл"><input type="file" accept=".csv,text/csv" onChange={(e) => { setCsvFile(e.target.files?.[0] || null); setCsvPreview(null); }} required /></Field>
          <Field label="Режим импорта"><select value={csvMode} onChange={(e) => { setCsvMode(e.target.value); setCsvPreview(null); }}><option value="NEW_ONLY">Только новые записи</option><option value="UPSERT_BY_CODE">Обновлять по коду заявки</option></select></Field>
          <p className="field-hint">Ожидаются столбцы из экспорта клуба: registrationCode, playerId, tournamentId, status, archived, ratingEligible, registeredAt, updatedAt, tags.</p>
          <div className="modal-actions"><Button onClick={() => setCsvOpen(false)}>Закрыть</Button><Button variant="primary" type="submit" disabled={busy || !csvFile}><FileUp size={15} /> {busy ? 'Проверяем…' : 'Проверить файл'}</Button></div>
        </form>
        {csvPreview && <div className="preview-box"><div className="preview-counts"><span><strong>{csvPreview.validRows}</strong> корректно</span><span><strong>{csvPreview.invalidRows}</strong> с ошибками</span></div><div className="preview-rows">{csvPreview.rows.map((row) => <div className={row.valid ? 'preview-row' : 'preview-row preview-row-error'} key={`${row.row}-${row.message}`}><span>Строка {row.row}</span><span>{row.message}</span></div>)}</div><div className="modal-actions"><Button onClick={() => setCsvPreview(null)}>Проверить другой файл</Button><Button variant="primary" disabled={busy || csvPreview.validRows === 0} onClick={applyCsv}>Применить корректные строки</Button></div></div>}
      </Modal>}

      {notesFor && <NotesDialog registration={notesFor} onClose={() => setNotesFor(null)} setNotice={setNotice} />}
    </>
  );
}

function NotesDialog({ registration, onClose, setNotice }) {
  const [notes, setNotes] = useState([]);
  const [body, setBody] = useState('');
  const [pinned, setPinned] = useState(false);
  const [editingNote, setEditingNote] = useState(null);
  const [editBody, setEditBody] = useState('');
  const [editPinned, setEditPinned] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const reload = useCallback(async () => {
    setLoading(true);
    try {
      setNotes(await apiRequest(`/registrations/${registration.id}/notes`));
      setError('');
    } catch (requestError) {
      setError(formatApiError(requestError));
    } finally {
      setLoading(false);
    }
  }, [registration.id]);
  useEffect(() => { reload(); }, [reload]);

  async function create(event) {
    event.preventDefault();
    try {
      await apiRequest(`/registrations/${registration.id}/notes`, jsonRequest('POST', { body, pinned }));
      setBody(''); setPinned(false); reload();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  async function remove(note) {
    if (!window.confirm('Удалить заметку?')) return;
    try {
      await apiRequest(`/registrations/${registration.id}/notes/${note.id}`, { method: 'DELETE' });
      reload();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  async function saveEdit(note) {
    try {
      await apiRequest(`/registrations/${registration.id}/notes/${note.id}`, jsonRequest('PUT', { body: editBody, pinned: editPinned }));
      setEditingNote(null);
      reload();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  return <Modal wide title="Заметки к заявке" description={`${registration.code} · ${registration.playerName} · ${registration.tournamentTitle}`} onClose={onClose}>
    {loading ? <Loading /> : error ? <ErrorBox error={error} onRetry={reload} /> : notes.length === 0 ? <EmptyState title="Заметок пока нет">Добавьте внутренний комментарий для команды.</EmptyState> : <div className="note-list">{notes.map((note) => <article className="note-card" key={note.id}><div className="note-top"><div><strong>{note.authorName}</strong><span className="cell-sub">{formatDate(note.createdAt, true)}{note.pinned ? ' · Закреплена' : ''}</span></div><div className="row-actions"><button className="icon-button" title="Изменить заметку" onClick={() => { setEditingNote(note.id); setEditBody(note.body); setEditPinned(note.pinned); }}><Pencil size={15} /></button><button className="icon-button" title="Удалить заметку" onClick={() => remove(note)}><X size={15} /></button></div></div>{editingNote === note.id ? <div className="note-edit"><textarea rows={3} value={editBody} onChange={(e) => setEditBody(e.target.value)} /><label className="checkbox-line"><input type="checkbox" checked={editPinned} onChange={(e) => setEditPinned(e.target.checked)} /> Закрепить заметку</label><div className="button-row"><Button size="small" onClick={() => setEditingNote(null)}>Отмена</Button><Button size="small" variant="primary" disabled={!editBody.trim()} onClick={() => saveEdit(note)}>Сохранить</Button></div></div> : <p>{note.body}</p>}</article>)}</div>}
    <form className="note-form" onSubmit={create}><Field label="Новая заметка"><textarea value={body} maxLength={4000} onChange={(e) => setBody(e.target.value)} placeholder="Комментарий для организаторов" required rows={3} /></Field><label className="checkbox-line"><input type="checkbox" checked={pinned} onChange={(e) => setPinned(e.target.checked)} /> Закрепить заметку</label><div className="modal-actions"><Button onClick={onClose}>Закрыть</Button><Button variant="primary" type="submit" disabled={!body.trim()}>Добавить заметку</Button></div></form>
  </Modal>;
}
