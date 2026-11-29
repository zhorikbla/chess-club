import { useCallback, useEffect, useMemo, useState } from 'react';
import { CalendarDays, Check, CirclePlus, Clock3, Pencil, UsersRound } from 'lucide-react';
import { apiRequest, formatApiError, jsonRequest } from '../api';
import { Button, EmptyState, ErrorBox, Field, Loading, Modal, PageHeading, StatusBadge, formatDate, statusLabel } from '../ui';

const CONTROLS = ['BULLET', 'BLITZ', 'RAPID', 'CLASSICAL'];
const TOURNAMENT_STATUSES = ['REGISTRATION_OPEN', 'REGISTRATION_CLOSED', 'IN_PROGRESS', 'FINISHED', 'CANCELLED'];
const controlNames = { BULLET: 'Bullet', BLITZ: 'Blitz', RAPID: 'Rapid', CLASSICAL: 'Classical' };
const emptyForm = { title: '', timeControl: 'RAPID', startDate: '', endDate: '', maxParticipants: 16, minRating: '', maxRating: '', status: 'REGISTRATION_OPEN' };

function localDateString(date = new Date()) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export default function TournamentsPage({ user, setNotice }) {
  const isAdmin = user.accessRoles.includes('ADMIN');
  const isPlayer = user.clubRole === 'PLAYER';
  const [tournaments, setTournaments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [activeFilter, setActiveFilter] = useState('all');
  const [editor, setEditor] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const result = await apiRequest('/tournaments?page=0&size=100&sort=startDate,asc');
      setTournaments(result.content || []);
      setError('');
    } catch (requestError) {
      setError(formatApiError(requestError));
    } finally {
      setLoading(false);
    }
  }, []);
  useEffect(() => { load(); }, [load]);

  const filtered = useMemo(() => tournaments.filter((tournament) => {
    const matchesText = `${tournament.title} ${tournament.timeControl}`.toLowerCase().includes(search.toLowerCase());
    const matchesActive = activeFilter === 'all' || (activeFilter === 'active' ? tournament.active : !tournament.active);
    return matchesText && matchesActive;
  }), [tournaments, search, activeFilter]);

  function openCreate() {
    setForm({ ...emptyForm });
    setEditor({ kind: 'create' });
  }

  function openEdit(tournament) {
    setForm({
      title: tournament.title,
      timeControl: tournament.timeControl,
      startDate: tournament.startDate,
      endDate: tournament.endDate,
      maxParticipants: tournament.maxParticipants,
      minRating: tournament.minRating ?? '',
      maxRating: tournament.maxRating ?? '',
      status: tournament.status,
    });
    setEditor({ kind: 'edit', tournament });
  }

  async function saveTournament(event) {
    event.preventDefault();
    const body = {
      ...form,
      maxParticipants: Number(form.maxParticipants),
      minRating: form.minRating === '' ? null : Number(form.minRating),
      maxRating: form.maxRating === '' ? null : Number(form.maxRating),
    };
    setBusy(true);
    try {
      const path = editor.kind === 'create' ? '/tournaments' : `/tournaments/${editor.tournament.id}`;
      await apiRequest(path, jsonRequest(editor.kind === 'create' ? 'POST' : 'PUT', body));
      setNotice({ message: editor.kind === 'create' ? 'Турнир создан.' : 'Изменения турнира сохранены.' });
      setEditor(null);
      load();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    } finally {
      setBusy(false);
    }
  }

  async function toggleActive(tournament) {
    try {
      await apiRequest(`/tournaments/${tournament.id}/active`, jsonRequest('PATCH', { active: !tournament.active }));
      setNotice({ message: tournament.active ? 'Турнир отключён.' : 'Турнир включён.' });
      load();
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  async function register(tournament) {
    if (!window.confirm(`Подать заявку на турнир «${tournament.title}»?`)) return;
    try {
      await apiRequest('/registrations', jsonRequest('POST', { tournamentId: tournament.id }));
      setNotice({ message: 'Заявка отправлена и ожидает рассмотрения.' });
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  function canRegister(tournament) {
    const today = localDateString();
    const ratingFits = (tournament.minRating == null || user.rating >= tournament.minRating)
      && (tournament.maxRating == null || user.rating <= tournament.maxRating);
    return isPlayer && tournament.active && tournament.status === 'REGISTRATION_OPEN'
      && tournament.startDate > today && ratingFits;
  }

  return <>
    <PageHeading eyebrow="КАЛЕНДАРЬ КЛУБА" title="Турниры" subtitle="Расписание, формат и условия участия."
      actions={isAdmin && <Button variant="primary" onClick={openCreate}><CirclePlus size={16} /> Новый турнир</Button>} />
    <div className="toolbar-card">
      <Field label="Поиск по названию"><input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Например, Осенний блиц" /></Field>
      <Field label="Показать"><select value={activeFilter} onChange={(e) => setActiveFilter(e.target.value)}><option value="all">Все турниры</option><option value="active">Включённые</option><option value="inactive">Отключённые</option></select></Field>
      <div className="toolbar-count">{filtered.length} турниров</div>
    </div>
    {error && <ErrorBox error={error} onRetry={load} />}
    {loading ? <Loading label="Загружаем турниры…" /> : filtered.length === 0 ? <EmptyState title="Турниры не найдены">Попробуйте изменить фильтр или поиск.</EmptyState> : (
      <div className="tournament-grid">{filtered.map((tournament) => {
        const places = tournament.maxParticipants;
        const noRatingLimits = tournament.minRating == null && tournament.maxRating == null;
        return <article className={`tournament-card${tournament.active ? '' : ' tournament-disabled'}`} key={tournament.id}>
          <div className="tournament-card-top"><span className="control-label"><Clock3 size={14} /> {controlNames[tournament.timeControl] || tournament.timeControl}</span><StatusBadge value={tournament.status} /></div>
          <h2>{tournament.title}</h2>
          <div className="tournament-dates"><CalendarDays size={16} /><span>{formatDate(tournament.startDate)}{tournament.endDate !== tournament.startDate && ` — ${formatDate(tournament.endDate)}`}</span></div>
          <div className="tournament-facts">
            <div><UsersRound size={15} /><span>До {places} участников</span></div>
            <div><span className="fact-label">Рейтинг</span><span>{noRatingLimits ? 'Без ограничений' : `${tournament.minRating ?? '—'} – ${tournament.maxRating ?? '—'}`}</span></div>
          </div>
          <div className="tournament-card-footer">
            {!tournament.active && <span className="muted">Турнир отключён</span>}
            {isPlayer && <Button variant="primary" disabled={!canRegister(tournament)} onClick={() => register(tournament)}>{canRegister(tournament) ? 'Подать заявку' : 'Регистрация недоступна'}</Button>}
            {isAdmin && <div className="button-row"><Button onClick={() => openEdit(tournament)}><Pencil size={15} /> Изменить</Button><Button onClick={() => toggleActive(tournament)}>{tournament.active ? 'Отключить' : 'Включить'}</Button></div>}
          </div>
        </article>;
      })}</div>
    )}

    {editor && <Modal wide title={editor.kind === 'create' ? 'Новый турнир' : 'Изменить турнир'} onClose={() => setEditor(null)}>
      <form className="form-stack" onSubmit={saveTournament}>
        <Field label="Название"><input maxLength={150} required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} /></Field>
        <div className="form-grid">
          <Field label="Контроль времени"><select value={form.timeControl} onChange={(e) => setForm({ ...form, timeControl: e.target.value })}>{CONTROLS.map((control) => <option value={control} key={control}>{controlNames[control]}</option>)}</select></Field>
          <Field label="Статус"><select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>{TOURNAMENT_STATUSES.map((status) => <option value={status} key={status}>{statusLabel(status)}</option>)}</select></Field>
          <Field label="Дата начала"><input type="date" required value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} /></Field>
          <Field label="Дата окончания"><input type="date" required value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} /></Field>
          <Field label="Максимум участников"><input type="number" min="2" max="500" required value={form.maxParticipants} onChange={(e) => setForm({ ...form, maxParticipants: e.target.value })} /></Field>
          <Field label="Минимальный рейтинг"><input type="number" min="0" max="3500" value={form.minRating} onChange={(e) => setForm({ ...form, minRating: e.target.value })} placeholder="Без ограничений" /></Field>
          <Field label="Максимальный рейтинг"><input type="number" min="0" max="3500" value={form.maxRating} onChange={(e) => setForm({ ...form, maxRating: e.target.value })} placeholder="Без ограничений" /></Field>
        </div>
        <div className="modal-actions"><Button onClick={() => setEditor(null)}>Отмена</Button><Button variant="primary" disabled={busy} type="submit"><Check size={15} /> {busy ? 'Сохраняем…' : 'Сохранить'}</Button></div>
      </form>
    </Modal>}
  </>;
}
