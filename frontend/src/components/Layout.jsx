import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

const USER_LINKS = [
  { to: '/inicio', label: 'Inicio' },
  { to: '/movimientos', label: 'Movimientos' },
  { to: '/presupuestos', label: 'Presupuestos' },
  { to: '/metas', label: 'Metas' },
  { to: '/estadisticas', label: 'Estadísticas' },
  { to: '/retos', label: 'Retos' },
];

const ADMIN_LINKS = [{ to: '/admin', label: 'Panel admin' }];

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const links = user?.role === 'ADMIN' ? ADMIN_LINKS : USER_LINKS;

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="app">
      <header className="navbar">
        <NavLink to="/" className="brand">Finan<span>Z</span></NavLink>
        <button className="menu-toggle" aria-label="Abrir menú" aria-expanded={open} onClick={() => setOpen(!open)}>
          ☰
        </button>
        <nav className={open ? 'nav open' : 'nav'} onClick={() => setOpen(false)}>
          {links.map((l) => (
            <NavLink key={l.to} to={l.to} className={({ isActive }) => (isActive ? 'active' : '')}>
              {l.label}
            </NavLink>
          ))}
          <div className="nav-user">
            {user?.role !== 'ADMIN' && <NavLink to="/categorias">Categorías</NavLink>}
            <NavLink to="/perfil">Perfil</NavLink>
            <button className="btn-link" onClick={handleLogout}>Salir</button>
          </div>
        </nav>
      </header>
      <main className="container">
        <Outlet />
      </main>
      <footer className="footer">FinanZ · Proyecto final Desarrollo Web 2</footer>
    </div>
  );
}
