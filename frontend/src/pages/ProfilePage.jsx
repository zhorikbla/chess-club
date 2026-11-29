import { KeyRound, Mail, ShieldCheck, UserRound } from 'lucide-react';
import { Button, PageHeading, statusLabel } from '../ui';

export default function ProfilePage({ user, onChangePassword }) {
  return <>
    <PageHeading eyebrow="МОЙ АККАУНТ" title="Профиль" subtitle="Личные данные и уровень доступа в шахматном клубе."
      actions={<Button onClick={onChangePassword}><KeyRound size={16} /> Сменить пароль</Button>} />
    <section className="profile-card">
      <div className="profile-identity"><div className="profile-avatar">{user.fullName?.slice(0, 1).toUpperCase()}</div><div><span className="eyebrow">ПРОФИЛЬ УЧАСТНИКА</span><h2>{user.fullName}</h2><p className="muted">{statusLabel(user.clubRole)}</p></div></div>
      <div className="profile-details">
        <div className="profile-detail"><span className="profile-detail-icon"><Mail size={17} /></span><span><small>ЭЛЕКТРОННАЯ ПОЧТА</small><strong>{user.email}</strong></span></div>
        <div className="profile-detail"><span className="profile-detail-icon"><UserRound size={17} /></span><span><small>РЕЙТИНГ</small><strong>{user.rating}</strong></span></div>
        <div className="profile-detail"><span className="profile-detail-icon"><ShieldCheck size={17} /></span><span><small>РОЛИ ДОСТУПА</small><strong>{(user.accessRoles || []).map(statusLabel).join(', ')}</strong></span></div>
      </div>
      <div className="profile-footnote">Данные профиля предоставлены сервером клуба.</div>
    </section>
  </>;
}
