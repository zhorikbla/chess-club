import { useCallback, useEffect, useState } from 'react';
import { Copy, KeyRound, Pencil, Plus, Search, Shield, UserRoundCheck, UserRoundX } from 'lucide-react';
import { apiRequest, formatApiError, jsonRequest, queryString } from '../api';
import { Button, EmptyState, ErrorBox, Field, Loading, Modal, PageHeading, Pager, StatusBadge, formatDate, statusLabel } from '../ui';

const blankUser = { fullName: '', email: '', rating: 1200, accessRoles: ['VIEWER'], active: true };

export default function UsersPage({ setNotice }) {
  const [page, setPage] = useState(null);
  const [pageNumber, setPageNumber] = useState(0);
  const [search, setSearch] = useState('');
  const [active, setActive] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [appliedActive, setAppliedActive] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [editor, setEditor] = useState(null);
  const [form, setForm] = useState(blankUser);
  const [temporaryPassword, setTemporaryPassword] = useState(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async (index = pageNumber) => {
    setLoading(true);
    try {
      const query = queryString({ page: index, size: 20, sort: 'createdAt,desc', search: appliedSearch, active: appliedActive });
      setPage(await apiRequest(`/admin/users?${query}`));
      setError('');
    } catch (requestError) {
      setError(formatApiError(requestError));
    } finally {
      setLoading(false);
    }
  }, [appliedActive, appliedSearch, pageNumber]);
  useEffect(() => { load(pageNumber); }, [load, pageNumber]);

  function apply(event) {
    event.preventDefault();
    setAppliedSearch(search);
    setAppliedActive(active);
    setPageNumber(0);
  }

  function openNew() {
    setForm({ ...blankUser });
    setEditor({ kind: 'create' });
  }

  function openEdit(user) {
    setForm({ fullName: user.fullName, email: user.email, rating: user.rating, accessRoles: [...user.accessRoles], active: user.active });
    setEditor({ kind: 'edit', user });
  }

  function toggleRole(role) {
    setForm((current) => ({ ...current, accessRoles: current.accessRoles.includes(role)
      ? current.accessRoles.filter((item) => item !== role)
      : [...current.accessRoles, role] }));
  }

  async function save(event) {
    event.preventDefault();
    if (!form.accessRoles.length) return setNotice({ type: 'error', message: 'Назначьте хотя бы одну роль.' });
    setBusy(true);
    try {
      if (editor.kind === 'create') {
        const result = await apiRequest('/admin/users', jsonRequest('POST', { ...form, rating: Number(form.rating) }));
        setTemporaryPassword(result);
      } else {
        await apiRequest(`/admin/users/${editor.user.id}`, jsonRequest('PUT', { ...form, rating: Number(form.rating) }));
        setEditor(null);
        setNotice({ message: 'Данные пользователя сохранены.' });
        load();
      }
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    } finally {
      setBusy(false);
    }
  }

  async function resetPassword(user) {
    if (!window.confirm(`Создать временный пароль для ${user.fullName}?`)) return;
    try {
      setTemporaryPassword(await apiRequest(`/admin/users/${user.id}/reset-password`, { method: 'POST' }));
    } catch (requestError) {
      setNotice({ type: 'error', message: formatApiError(requestError) });
    }
  }

  async function copyPassword() {
    await navigator.clipboard.writeText(temporaryPassword.temporaryPassword);
    setNotice({ message: 'Временный пароль скопирован.' });
  }

  const users = page?.content || [];
  return <>
    <PageHeading eyebrow="НАСТРОЙКИ КЛУБА" title="Пользователи" subtitle="Учётные записи, роли и доступ к системе."
      actions={<Button variant="primary" onClick={openNew}><Plus size={16} /> Добавить пользователя</Button>} />
    <form className="toolbar-card user-filters" onSubmit={apply}>
      <Field label="Имя или email"><div className="input-icon"><Search size={16} /><input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Поиск пользователя" /></div></Field>
      <Field label="Статус учётной записи"><select value={active} onChange={(e) => setActive(e.target.value)}><option value="">Все</option><option value="true">Активные</option><option value="false">Отключённые</option></select></Field>
      <Button variant="primary" type="submit">Применить</Button>
    </form>
    {error && <ErrorBox error={error} onRetry={load} />}
    {loading ? <Loading label="Загружаем пользователей…" /> : users.length === 0 ? <EmptyState title="Пользователи не найдены" /> : <div className="table-card"><div className="table-scroll"><table className="data-table"><thead><tr><th>Пользователь</th><th>Рейтинг</th><th>Роли</th><th>Создан</th><th>Доступ</th><th className="actions-col">Действия</th></tr></thead><tbody>{users.map((user) => <tr key={user.id}>
      <td><div className="user-cell"><span className="avatar-small">{user.fullName?.slice(0, 1).toUpperCase()}</span><span><span className="primary-cell">{user.fullName}</span><span className="cell-sub">{user.email}</span></span></div></td>
      <td className="rating-cell">{user.rating}</td>
      <td><div className="tag-list">{user.accessRoles.map((role) => <StatusBadge key={role} value={role} quiet />)}</div></td>
      <td className="nowrap">{formatDate(user.createdAt)}</td>
      <td><div className="access-state">{user.active ? <><UserRoundCheck size={15} /> Активен</> : <><UserRoundX size={15} /> Отключён</>}{user.mustChangePassword && <span className="cell-sub">Смена пароля при входе</span>}</div></td>
      <td><div className="row-actions"><button className="icon-button" title="Редактировать" onClick={() => openEdit(user)}><Pencil size={16} /></button><button className="icon-button" title="Сбросить пароль" onClick={() => resetPassword(user)}><KeyRound size={16} /></button></div></td>
    </tr>)}</tbody></table></div><Pager page={page} onPageChange={setPageNumber} /></div>}

    {editor && <Modal title={editor.kind === 'create' ? 'Новая учётная запись' : 'Профиль пользователя'} description="Данные используются для входа и назначения прав." onClose={() => setEditor(null)}>
      <form className="form-stack" onSubmit={save}>
        <Field label="ФИО"><input maxLength={100} required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></Field>
        <Field label="Email"><input type="email" maxLength={255} required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></Field>
        <Field label="Рейтинг"><input type="number" min="0" max="3500" required value={form.rating} onChange={(e) => setForm({ ...form, rating: e.target.value })} /></Field>
        <fieldset className="role-fieldset"><legend>Роли доступа</legend>{['VIEWER', 'EDITOR', 'ADMIN'].map((role) => <label className="checkbox-line" key={role}><input type="checkbox" checked={form.accessRoles.includes(role)} onChange={() => toggleRole(role)} /><span>{statusLabel(role)}</span></label>)}</fieldset>
        <label className="checkbox-line"><input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} /> Учётная запись активна</label>
        {editor.kind === 'create' && <p className="field-hint">Система создаст временный пароль и покажет его один раз после сохранения.</p>}
        <div className="modal-actions"><Button onClick={() => setEditor(null)}>Отмена</Button><Button variant="primary" type="submit" disabled={busy}>{busy ? 'Сохраняем…' : 'Сохранить'}</Button></div>
      </form>
    </Modal>}

    {temporaryPassword && <Modal title="Временный пароль" description="Скопируйте его и передайте пользователю безопасным способом. Повторно пароль показать нельзя." onClose={() => { setTemporaryPassword(null); setEditor(null); load(); }}>
      <div className="temporary-password"><Shield size={19} /><code>{temporaryPassword.temporaryPassword}</code><button className="icon-button" title="Скопировать" onClick={copyPassword}><Copy size={16} /></button></div>
      <p className="field-hint">При первом входе пользователь должен будет заменить пароль.</p>
      <div className="modal-actions"><Button variant="primary" onClick={() => { setTemporaryPassword(null); setEditor(null); load(); }}>Готово</Button></div>
    </Modal>}
  </>;
}
