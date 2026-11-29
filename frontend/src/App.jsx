import { useCallback, useEffect, useMemo, useState } from 'react';
import { Archive, BarChart3, CalendarDays, ChevronDown, ClipboardList, LogOut, Menu, UserCog, UserRound } from 'lucide-react';
import { apiRequest, clearSession, currentSession, formatApiError, jsonRequest, saveSession } from './api';
import LoginPage from './pages/LoginPage';
import ChangePasswordPage from './pages/ChangePasswordPage';
import RegistrationsPage from './pages/RegistrationsPage';
import TournamentsPage from './pages/TournamentsPage';
import UsersPage from './pages/UsersPage';
import AnalyticsPage from './pages/AnalyticsPage';
import AuditPage from './pages/AuditPage';
import ProfilePage from './pages/ProfilePage';
import { Button, Loading, Notice } from './ui';

const ICONS = {
  registrations: ClipboardList,
  tournaments: CalendarDays,
  analytics: BarChart3,
  users: UserCog,
  audit: Archive,
  profile: UserRound,
};

export default function App() {
  const [session, setSession] = useState(() => currentSession());
  const [user, setUser] = useState(null);
  const [activePage, setActivePage] = useState('registrations');
  const [loading, setLoading] = useState(Boolean(currentSession()?.accessToken));
  const [notice, setNotice] = useState(null);
  const [passwordMode, setPasswordMode] = useState(false);
  const [mobileNav, setMobileNav] = useState(false);

  const signOutLocal = useCallback(() => {
    clearSession();
    setSession(null);
    setUser(null);
    setPasswordMode(false);
  }, []);

  const loadUser = useCallback(async (savedSession) => {
    try {
      const current = await apiRequest('/auth/me');
      setUser(current);
      setPasswordMode(Boolean(current.mustChangePassword));
      setSession(currentSession() || savedSession);
      setActivePage('registrations');
    } catch {
      signOutLocal();
    } finally {
      setLoading(false);
    }
  }, [signOutLocal]);

  useEffect(() => {
    const onSessionExpired = () => {
      setSession(null);
      setUser(null);
      setPasswordMode(false);
    };
    const onSessionUpdated = () => setSession(currentSession());
    window.addEventListener('chess-session-expired', onSessionExpired);
    window.addEventListener('chess-session-updated', onSessionUpdated);
    return () => {
      window.removeEventListener('chess-session-expired', onSessionExpired);
      window.removeEventListener('chess-session-updated', onSessionUpdated);
    };
  }, []);

  useEffect(() => {
    const saved = currentSession();
    if (saved?.accessToken) loadUser(saved);
    else setLoading(false);
  }, [loadUser]);

  async function handleLogin(tokens) {
    saveSession(tokens);
    setSession(tokens);
    setLoading(true);
    await loadUser(tokens);
  }

  async function passwordChanged(updatedSession) {
    setSession(updatedSession);
    const current = await apiRequest('/auth/me');
    setUser(current);
    setPasswordMode(false);
    setNotice({ message: 'Пароль изменён.' });
  }

  async function logout() {
    const saved = currentSession();
    try {
      if (saved?.refreshToken) await apiRequest('/auth/logout', jsonRequest('POST', { refreshToken: saved.refreshToken }));
    } catch (error) {
      setNotice({ type: 'error', message: `Сеанс завершён на этом устройстве. ${formatApiError(error)}` });
    } finally {
      signOutLocal();
    }
  }

  const accessRoles = user?.accessRoles || [];
  const isAdmin = accessRoles.includes('ADMIN');
  const isStaff = accessRoles.includes('EDITOR') || isAdmin;
  const navigation = useMemo(() => {
    const items = [
      { id: 'registrations', label: isStaff ? 'Заявки' : 'Мои заявки', group: 'КЛУБ' },
      { id: 'tournaments', label: 'Турниры' },
    ];
    if (isStaff) items.push({ id: 'analytics', label: 'Аналитика', group: 'ОБЗОР' });
    if (isAdmin) items.push({ id: 'users', label: 'Пользователи', group: 'АДМИНИСТРИРОВАНИЕ' });
    if (isAdmin) items.push({ id: 'audit', label: 'Журнал аудита' });
    items.push({ id: 'profile', label: 'Профиль', group: 'АККАУНТ' });
    return items;
  }, [isAdmin, isStaff]);

  if (loading) return <div className="app-loading"><Loading label="Подключаемся к клубу…" /></div>;
  if (!session || !user) return <><LoginPage onLogin={handleLogin} onHelp={() => setNotice({ type: 'info', message: 'Обратитесь к администратору клуба за учётной записью или сбросом пароля.' })} /><Notice notice={notice} onClose={() => setNotice(null)} /></>;
  if (passwordMode || user.mustChangePassword) return <ChangePasswordPage session={session} onChanged={passwordChanged} />;

  const CurrentIcon = ICONS[activePage] || ClipboardList;
  return (
    <div className="app-shell">
      <aside className={`sidebar${mobileNav ? ' sidebar-open' : ''}`}>
        <div className="sidebar-brand"><div className="brand-mark brand-mark-small">♞</div><div><strong>Шахматный клуб</strong><span>СИСТЕМА УПРАВЛЕНИЯ</span></div></div>
        <div className="sidebar-section-label">РАБОЧЕЕ ПРОСТРАНСТВО</div>
        <nav className="side-nav" aria-label="Основная навигация">
          {navigation.map((item) => {
            const Icon = ICONS[item.id];
            return <div key={item.id}>
              {item.group && <div className="nav-group-label">{item.group}</div>}
              <button className={`nav-item${activePage === item.id ? ' nav-item-active' : ''}`} onClick={() => { setActivePage(item.id); setMobileNav(false); }}><Icon size={17} /><span>{item.label}</span>{activePage === item.id && <span className="nav-active-mark" />}</button>
            </div>;
          })}
        </nav>
        <div className="sidebar-bottom"><div className="online-dot" /> Сервис клуба активен</div>
      </aside>

      {mobileNav && <button className="sidebar-scrim" aria-label="Закрыть меню" onClick={() => setMobileNav(false)} />}
      <div className="main-column">
        <header className="topbar">
          <button className="icon-button mobile-menu-button" aria-label="Меню" onClick={() => setMobileNav(!mobileNav)}><Menu size={19} /></button>
          <div className="breadcrumbs"><span>Шахматный клуб</span><span className="breadcrumb-separator">/</span><strong><CurrentIcon size={15} />{navigation.find((item) => item.id === activePage)?.label}</strong></div>
          <div className="topbar-user"><div className="avatar-small">{user.fullName?.slice(0, 1).toUpperCase()}</div><div className="topbar-user-copy"><strong>{user.fullName}</strong><span>{isAdmin ? 'Администратор' : accessRoles.includes('EDITOR') ? 'Редактор' : 'Игрок'}</span></div><ChevronDown className="muted" size={15} /><Button className="logout-button" onClick={logout}><LogOut size={15} /> Выйти</Button></div>
        </header>

        <main className="page-content">
          {activePage === 'registrations' && <RegistrationsPage user={user} setNotice={setNotice} />}
          {activePage === 'tournaments' && <TournamentsPage user={user} setNotice={setNotice} />}
          {activePage === 'analytics' && isStaff && <AnalyticsPage />}
          {activePage === 'users' && isAdmin && <UsersPage setNotice={setNotice} />}
          {activePage === 'audit' && isAdmin && <AuditPage />}
          {activePage === 'profile' && <ProfilePage user={user} onChangePassword={() => setPasswordMode(true)} />}
        </main>
      </div>
      <Notice notice={notice} onClose={() => setNotice(null)} />
    </div>
  );
}
