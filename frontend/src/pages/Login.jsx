import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { errorMessage, fieldErrors } from '../api/client.js';
import Field from '../components/Field.jsx';
import { useAuth } from '../context/AuthContext.jsx';

export default function Login() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);

  if (user) return <Navigate to="/" replace />;

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setErrors({});
    setSending(true);
    try {
      const u = await login(form.email, form.password);
      const from = location.state?.from?.pathname;
      navigate(from && u.role === 'USER' ? from : u.role === 'ADMIN' ? '/admin' : '/inicio', { replace: true });
    } catch (err) {
      setErrors(fieldErrors(err));
      setError(errorMessage(err));
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={submit} noValidate>
        <h1 className="brand brand-lg">Finan<span>Z</span></h1>
        <p className="muted">Bienvenido/a. Ingresa para continuar.</p>
        {error && <div className="alert alert-danger">{error}</div>}
        <Field label="Correo electrónico" error={errors.email}>
          <input type="email" autoComplete="email" placeholder="usuario@correo.com" value={form.email}
                 onChange={(e) => setForm({ ...form, email: e.target.value })} required />
        </Field>
        <Field label="Contraseña" error={errors.password}>
          <input type="password" autoComplete="current-password" placeholder="••••••••" value={form.password}
                 onChange={(e) => setForm({ ...form, password: e.target.value })} required />
        </Field>
        <button className="btn btn-primary btn-block" disabled={sending}>
          {sending ? 'Ingresando…' : 'Iniciar sesión'}
        </button>
        <p className="center">¿No tienes cuenta? <Link to="/registro">Crear cuenta</Link></p>
        <p className="center small"><Link to="/recuperar">Recuperar contraseña</Link></p>
      </form>
    </div>
  );
}
