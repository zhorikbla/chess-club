import { useEffect } from 'react';
import { X } from 'lucide-react';

export const STATUS_LABELS = {
  PENDING: 'На рассмотрении',
  CONFIRMED: 'Подтверждена',
  REJECTED: 'Отклонена',
  CANCELLED: 'Отменена',
  REGISTRATION_OPEN: 'Регистрация открыта',
  REGISTRATION_CLOSED: 'Регистрация закрыта',
  IN_PROGRESS: 'Идёт',
  FINISHED: 'Завершён',
  CANCELLED_TOURNAMENT: 'Отменён',
  VIEWER: 'Игрок',
  EDITOR: 'Редактор',
  ADMIN: 'Администратор',
};

export function statusLabel(value) {
  return STATUS_LABELS[value] || value || '—';
}

export function formatDate(value, withTime = false) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return new Intl.DateTimeFormat('ru-RU', withTime
    ? { dateStyle: 'short', timeStyle: 'short' }
    : { dateStyle: 'medium' }).format(date);
}

export function Button({ variant = 'secondary', size, className = '', children, ...props }) {
  return (
    <button type="button" className={`button button-${variant}${size ? ` button-${size}` : ''} ${className}`.trim()} {...props}>
      {children}
    </button>
  );
}

export function Modal({ title, description, onClose, children, wide = false }) {
  useEffect(() => {
    const closeOnEscape = (event) => event.key === 'Escape' && onClose();
    window.addEventListener('keydown', closeOnEscape);
    return () => window.removeEventListener('keydown', closeOnEscape);
  }, [onClose]);

  return (
    <div className="modal-backdrop" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
      <section className={`modal${wide ? ' modal-wide' : ''}`} role="dialog" aria-modal="true" aria-labelledby="modal-title">
        <header className="modal-header">
          <div>
            <h2 id="modal-title">{title}</h2>
            {description && <p>{description}</p>}
          </div>
          <button className="icon-button" aria-label="Закрыть" onClick={onClose}><X size={19} /></button>
        </header>
        <div className="modal-body">{children}</div>
      </section>
    </div>
  );
}

export function Field({ label, hint, children, className = '' }) {
  return (
    <label className={`field ${className}`.trim()}>
      <span className="field-label">{label}</span>
      {children}
      {hint && <span className="field-hint">{hint}</span>}
    </label>
  );
}

export function Pager({ page, onPageChange }) {
  if (!page || page.totalPages <= 1) return null;
  return (
    <div className="pager">
      <span className="muted">Страница {page.number + 1} из {page.totalPages} · записей: {page.totalElements}</span>
      <div className="button-row">
        <Button size="small" disabled={page.first} onClick={() => onPageChange(page.number - 1)}>Назад</Button>
        <Button size="small" disabled={page.last} onClick={() => onPageChange(page.number + 1)}>Дальше</Button>
      </div>
    </div>
  );
}

export function StatusBadge({ value, quiet = false }) {
  const className = value === 'CONFIRMED' || value === 'REGISTRATION_OPEN' || value === 'ADMIN'
    ? 'badge badge-positive'
    : value === 'PENDING' || value === 'IN_PROGRESS' || value === 'EDITOR'
      ? 'badge badge-neutral'
      : 'badge badge-muted';
  return <span className={`${className}${quiet ? ' badge-quiet' : ''}`}>{statusLabel(value)}</span>;
}

export function Loading({ label = 'Загружаем…' }) {
  return <div className="loading"><span className="spinner" />{label}</div>;
}

export function EmptyState({ title, children }) {
  return <div className="empty-state"><span className="empty-mark">♞</span><strong>{title}</strong>{children && <p>{children}</p>}</div>;
}

export function Notice({ notice, onClose }) {
  useEffect(() => {
    if (!notice) return undefined;
    const timer = window.setTimeout(onClose, notice.type === 'error' ? 6500 : 3500);
    return () => window.clearTimeout(timer);
  }, [notice, onClose]);
  if (!notice) return null;
  return <div className={`notice notice-${notice.type || 'success'}`} role="status">{notice.message}<button onClick={onClose} aria-label="Закрыть уведомление"><X size={15} /></button></div>;
}

export function PageHeading({ eyebrow, title, subtitle, actions }) {
  return (
    <div className="page-heading">
      <div>
        {eyebrow && <div className="eyebrow">{eyebrow}</div>}
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {actions && <div className="page-heading-actions">{actions}</div>}
    </div>
  );
}

export function StatCard({ label, value, detail, icon: Icon }) {
  return (
    <article className="stat-card">
      <div className="stat-top"><span>{label}</span>{Icon && <Icon size={17} />}</div>
      <strong>{value ?? '—'}</strong>
      {detail && <small>{detail}</small>}
    </article>
  );
}

export function ErrorBox({ error, onRetry }) {
  if (!error) return null;
  return <div className="inline-error"><span>{error}</span>{onRetry && <Button size="small" onClick={onRetry}>Повторить</Button>}</div>;
}
