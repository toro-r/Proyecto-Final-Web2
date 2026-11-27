import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { errorMessage, fieldErrors } from '../api/client.js';
import Field from '../components/Field.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';

export default function Register() {
  const { user, register } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [form, setForm] = useState({ nombre: '', email: '', password: '', confirm: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);

  if (user) return <Navigate to="/" replace />;

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (form.password !== form.confirm) {
      setErrors({ confirm: 'Las contraseñas no coinciden' });
      return;
    }
    setErrors({});
    setSending(true);
    try {
      await register(form.nombre, form.email, form.password);
      toast('¡Cuenta creada! Bienvenido/a a FinanZ');
      navigate('/inicio', { replace: true });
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
        <p className="muted">Crea tu cuenta y toma el control de tus finanzas.</p>
        {error && <div className="alert alert-danger">{error}</div>}
        <Field label="Nombre" error={errors.nombre}>
          <input value={form.nombre} onChange={set('nombre')} autoComplete="name" required />
        </Field>
        <Field label="Correo electrónico" error={errors.email}>
          <input type="email" value={form.email} onChange={set('email')} autoComplete="email" required />
        </Field>
        <Field label="Contraseña" error={errors.password} hint="Mínimo 8 caracteres, con letras y números">
          <input type="password" value={form.password} onChange={set('password')} autoComplete="new-password" required />
        </Field>
        <Field label="Confirmar contraseña" error={errors.confirm}>
          <input type="password" value={form.confirm} onChange={set('confirm')} autoComplete="new-password" required />
        </Field>
        <button className="btn btn-primary btn-block" disabled={sending}>
          {sending ? 'Creando…' : 'Crear cuenta'}
        </button>
        <p className="center">¿Ya tienes cuenta? <Link to="/login">Inicia sesión</Link></p>
      </form>
    </div>
  );
}
