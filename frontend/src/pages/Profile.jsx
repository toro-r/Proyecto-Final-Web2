import { useState } from 'react';
import { errorMessage, fieldErrors } from '../api/client.js';
import { userApi } from '../api/services.js';
import Field from '../components/Field.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { CURRENCIES } from '../utils/format.js';

/** RF-02: datos básicos, moneda y preferencias de visualización. */
export default function Profile() {
  const { user, setUser } = useAuth();
  const toast = useToast();
  const [form, setForm] = useState({
    nombre: user.nombre, moneda: user.moneda, tema: user.tema, umbralAlerta: user.umbralAlerta,
  });
  const [pwd, setPwd] = useState({ actual: '', nueva: '', confirm: '' });
  const [errors, setErrors] = useState({});
  const [pwdErrors, setPwdErrors] = useState({});

  const saveProfile = async (e) => {
    e.preventDefault();
    setErrors({});
    try {
      const updated = await userApi.update({ ...form, umbralAlerta: Number(form.umbralAlerta) });
      setUser(updated);
      toast('Perfil actualizado');
    } catch (err) {
      setErrors(fieldErrors(err));
      toast(errorMessage(err), 'error');
    }
  };

  const savePassword = async (e) => {
    e.preventDefault();
    if (pwd.nueva !== pwd.confirm) { setPwdErrors({ confirm: 'Las contraseñas no coinciden' }); return; }
    setPwdErrors({});
    try {
      await userApi.changePassword({ actual: pwd.actual, nueva: pwd.nueva });
      setPwd({ actual: '', nueva: '', confirm: '' });
      toast('Contraseña actualizada');
    } catch (err) {
      setPwdErrors(fieldErrors(err));
      toast(errorMessage(err), 'error');
    }
  };

  return (
    <section>
      <div className="page-header"><h1>Mi perfil</h1></div>
      <div className="grid two-cols">
        <form className="card" onSubmit={saveProfile} noValidate>
          <h2>Datos y preferencias</h2>
          <Field label="Correo"><input value={user.email} disabled /></Field>
          <Field label="Nombre" error={errors.nombre}>
            <input value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} />
          </Field>
          <Field label="Moneda" error={errors.moneda}>
            <select value={form.moneda} onChange={(e) => setForm({ ...form, moneda: e.target.value })}>
              {CURRENCIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </Field>
          <Field label="Tema" error={errors.tema}>
            <select value={form.tema} onChange={(e) => setForm({ ...form, tema: e.target.value })}>
              <option value="claro">Claro</option>
              <option value="oscuro">Oscuro</option>
            </select>
          </Field>
          {user.role === 'USER' && (
            <Field label={`Umbral de alerta de presupuesto: ${form.umbralAlerta}%`} error={errors.umbralAlerta}
                   hint="Recibirás un aviso cuando el gasto alcance este porcentaje del presupuesto.">
              <input type="range" min="10" max="100" step="5" value={form.umbralAlerta}
                     onChange={(e) => setForm({ ...form, umbralAlerta: Number(e.target.value) })} />
            </Field>
          )}
          <button className="btn btn-primary">Guardar cambios</button>
        </form>

        <form className="card" onSubmit={savePassword} noValidate>
          <h2>Cambiar contraseña</h2>
          <Field label="Contraseña actual" error={pwdErrors.actual}>
            <input type="password" autoComplete="current-password" value={pwd.actual} onChange={(e) => setPwd({ ...pwd, actual: e.target.value })} />
          </Field>
          <Field label="Nueva contraseña" error={pwdErrors.nueva} hint="Mínimo 8 caracteres, con letras y números">
            <input type="password" autoComplete="new-password" value={pwd.nueva} onChange={(e) => setPwd({ ...pwd, nueva: e.target.value })} />
          </Field>
          <Field label="Confirmar nueva contraseña" error={pwdErrors.confirm}>
            <input type="password" autoComplete="new-password" value={pwd.confirm} onChange={(e) => setPwd({ ...pwd, confirm: e.target.value })} />
          </Field>
          <button className="btn btn-primary">Actualizar contraseña</button>
        </form>
      </div>
    </section>
  );
}
