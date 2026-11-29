import { useState } from 'react';
import { ArrowRight, CircleHelp, Mail, LockKeyhole } from 'lucide-react';
import { apiRequest, formatApiError, jsonRequest } from '../api';
import { Button, Field } from '../ui';

export default function LoginPage({ onLogin, onHelp }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    try {
      const session = await apiRequest('/auth/login', jsonRequest('POST', { email, password }));
      onLogin(session);
    } catch (requestError) {
      setError(formatApiError(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="login-layout">
      <section className="login-intro">
        <div className="brand-mark">♞</div>
        <div className="eyebrow">ШАХМАТНЫЙ КЛУБ</div>
        <h1>Турниры начинаются<br />с хорошего хода.</h1>
        <p>Заявки, турниры и всё важное для игроков и организаторов — в одном месте.</p>
        <div className="login-rule"><span /> 64 клетки. Один клуб.</div>
      </section>
      <section className="login-card-wrap">
        <form className="login-card" onSubmit={submit}>
          <div className="eyebrow">ЛИЧНЫЙ КАБИНЕТ</div>
          <h2>С возвращением</h2>
          <p className="muted">Войдите, чтобы продолжить работу.</p>
          {error && <div className="inline-error">{error}</div>}
          <Field label="Электронная почта">
            <div className="input-icon"><Mail size={17} /><input autoComplete="username" type="email" required value={email} onChange={(event) => setEmail(event.target.value)} placeholder="name@example.com" /></div>
          </Field>
          <Field label="Пароль">
            <div className="input-icon"><LockKeyhole size={17} /><input autoComplete="current-password" type="password" required value={password} onChange={(event) => setPassword(event.target.value)} placeholder="Введите пароль" /></div>
          </Field>
          <Button variant="primary" className="button-full" disabled={busy} type="submit">{busy ? 'Входим…' : <>Войти <ArrowRight size={17} /></>}</Button>
          <button className="text-button help-link" type="button" onClick={onHelp}><CircleHelp size={15} /> Не получается войти?</button>
        </form>
        <div className="login-footnote">УЧЁТНАЯ ЗАПИСЬ ВЫДАЁТСЯ АДМИНИСТРАТОРОМ КЛУБА</div>
      </section>
    </main>
  );
}
