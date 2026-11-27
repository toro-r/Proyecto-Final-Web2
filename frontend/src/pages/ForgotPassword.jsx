import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { errorMessage, fieldErrors } from '../api/client.js';
import { authApi } from '../api/services.js';
import Field from '../components/Field.jsx';
import { useToast } from '../context/ToastContext.jsx';

/** Recuperación en dos pasos: solicitar código y definir nueva contraseña. */
export default function ForgotPassword() {
  const toast = useToast();
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [email, setEmail] = useState('');
  const [info, setInfo] = useState(null);
  const [form, setForm] = useState({ token: '', nuevaPassword: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);

  const requestCode = async (e) => {
    e.preventDefault();
    setError(''); setErrors({}); setSending(true);
    try {
      const res = await authApi.forgot({ email });
      setInfo(res);
      if (res.detalle) setForm((f) => ({ ...f, token: res.detalle }));
      setStep(2);
    } catch (err) {
      setErrors(fieldErrors(err)); setError(errorMessage(err));
    } finally { setSending(false); }
  };

  const reset = async (e) => {
    e.preventDefault();
    setError(''); setErrors({}); setSending(true);
    try {
      await authApi.reset(form);
      toast('Contraseña actualizada. Ya puedes iniciar sesión.');
      navigate('/login');
    } catch (err) {
      setErrors(fieldErrors(err)); setError(errorMessage(err));
    } finally { setSending(false); }
  };

  return (
    <div className="auth-page">
      {step === 1 ? (
        <form className="auth-card" onSubmit={requestCode} noValidate>
          <h1 className="brand brand-lg">Finan<span>Z</span></h1>
          <h2>Recuperar contraseña</h2>
          <p className="muted">Te generaremos un código para restablecer tu contraseña.</p>
          {error && <div className="alert alert-danger">{error}</div>}
          <Field label="Correo electrónico" error={errors.email}>
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          </Field>
          <button className="btn btn-primary btn-block" disabled={sending}>Solicitar código</button>
          <p className="center small"><Link to="/login">Volver al inicio de sesión</Link></p>
        </form>
      ) : (
        <form className="auth-card" onSubmit={reset} noValidate>
          <h1 className="brand brand-lg">Finan<span>Z</span></h1>
          <h2>Nueva contraseña</h2>
          <div className="alert alert-info">
            {info?.mensaje}
            {info?.detalle && <><br /><small>Modo demo: el código se completó automáticamente (en producción llegaría por correo).</small></>}
          </div>
          {error && <div className="alert alert-danger">{error}</div>}
          <Field label="Código de recuperación" error={errors.token}>
            <input value={form.token} onChange={(e) => setForm({ ...form, token: e.target.value })} required />
          </Field>
          <Field label="Nueva contraseña" error={errors.nuevaPassword} hint="Mínimo 8 caracteres, con letras y números">
            <input type="password" value={form.nuevaPassword} autoComplete="new-password"
                   onChange={(e) => setForm({ ...form, nuevaPassword: e.target.value })} required />
          </Field>
          <button className="btn btn-primary btn-block" disabled={sending}>Guardar contraseña</button>
          <p className="center small"><button type="button" className="btn-link" onClick={() => setStep(1)}>Solicitar otro código</button></p>
        </form>
      )}
    </div>
  );
}
