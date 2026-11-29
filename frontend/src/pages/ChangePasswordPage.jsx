import { useState } from 'react';
import { KeyRound, ShieldCheck } from 'lucide-react';
import { apiRequest, formatApiError, jsonRequest, saveSession } from '../api';
import { Button, Field } from '../ui';

export default function ChangePasswordPage({ session, onChanged }) {
  const [oldPassword, setOldPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [repeat, setRepeat] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setError('');
    if (newPassword !== repeat) return setError('Новые пароли не совпадают.');
    if (newPassword.length < 12) return setError('Пароль должен содержать не менее 12 символов.');
    setBusy(true);
    try {
      const result = await apiRequest('/auth/change-password', jsonRequest('POST', { oldPassword, newPassword }));
      const updated = { ...session, accessToken: result.accessToken, mustChangePassword: false };
      saveSession(updated);
      await onChanged(updated);
    } catch (requestError) {
      setError(formatApiError(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="force-password-layout">
      <form className="password-card" onSubmit={submit}>
        <div className="password-icon"><ShieldCheck size={24} /></div>
        <div className="eyebrow">ЗАЩИТА АККАУНТА</div>
        <h1>Задайте новый пароль</h1>
        <p className="muted">Для первой работы с временным паролем нужно создать личный пароль.</p>
        {error && <div className="inline-error">{error}</div>}
        <Field label="Временный пароль"><input autoComplete="current-password" type="password" value={oldPassword} onChange={(event) => setOldPassword(event.target.value)} required /></Field>
        <Field label="Новый пароль" hint="Не менее 12 символов"><input autoComplete="new-password" type="password" minLength={12} value={newPassword} onChange={(event) => setNewPassword(event.target.value)} required /></Field>
        <Field label="Повторите новый пароль"><input autoComplete="new-password" type="password" minLength={12} value={repeat} onChange={(event) => setRepeat(event.target.value)} required /></Field>
        <Button variant="primary" className="button-full" disabled={busy} type="submit"><KeyRound size={16} /> {busy ? 'Сохраняем…' : 'Сменить пароль'}</Button>
      </form>
    </main>
  );
}
