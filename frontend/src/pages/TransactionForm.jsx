import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { errorMessage, fieldErrors } from '../api/client.js';
import { categoryApi, transactionApi } from '../api/services.js';
import Field from '../components/Field.jsx';
import Loader from '../components/Loader.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { money, todayIso } from '../utils/format.js';

const EMPTY = { tipo: 'GASTO', categoryId: '', monto: '', fecha: todayIso(), descripcion: '' };

/** M3. Registro / edición de movimiento: tipo, categoría, monto, fecha y descripción. */
export default function TransactionForm() {
  const { id } = useParams();
  const editing = Boolean(id);
  const { user } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [form, setForm] = useState(EMPTY);
  const [categories, setCategories] = useState([]);
  const [recent, setRecent] = useState([]);
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(editing);
  const [sending, setSending] = useState(false);

  useEffect(() => {
    categoryApi.list().then(setCategories).catch(() => {});
    transactionApi.list({}).then((l) => setRecent(l.slice(0, 5))).catch(() => {});
    if (editing) {
      transactionApi.get(id)
        .then((t) => setForm({ tipo: t.tipo, categoryId: String(t.categoryId), monto: String(t.monto), fecha: t.fecha, descripcion: t.descripcion || '' }))
        .catch((e) => setError(errorMessage(e)))
        .finally(() => setLoading(false));
    }
  }, [id, editing]);

  const options = categories.filter((c) => c.tipo === form.tipo);

  const validate = () => {
    const e = {};
    if (!form.categoryId) e.categoryId = 'Selecciona una categoría';
    if (!form.monto || Number(form.monto) <= 0) e.monto = 'El monto debe ser mayor que cero';
    else if (!/^\d+(\.\d{1,2})?$/.test(form.monto)) e.monto = 'Usa solo números y máximo 2 decimales (ej. 35000 o 35000.50)';
    if (!form.fecha) e.fecha = 'La fecha es obligatoria';
    else if (form.fecha > todayIso()) e.fecha = 'La fecha no puede ser futura';
    return e;
  };

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    const v = validate();
    setErrors(v);
    if (Object.keys(v).length) return;
    setSending(true);
    // El monto se envía como texto numérico para no perder precisión (el backend lo recibe como BigDecimal).
    const body = { ...form, categoryId: Number(form.categoryId), monto: form.monto, descripcion: form.descripcion || null };
    try {
      if (editing) {
        await transactionApi.update(id, body);
        toast('Movimiento actualizado');
        navigate('/movimientos');
      } else {
        const created = await transactionApi.create(body);
        toast('Movimiento registrado');
        setRecent((r) => [created, ...r].slice(0, 5));
        setForm({ ...EMPTY, tipo: form.tipo, fecha: form.fecha });
      }
    } catch (err) {
      setErrors(fieldErrors(err));
      setError(errorMessage(err));
    } finally {
      setSending(false);
    }
  };

  if (loading) return <Loader />;

  return (
    <section>
      <div className="page-header">
        <h1>{editing ? 'Editar movimiento' : 'Registrar movimiento'}</h1>
        <Link to="/movimientos" className="btn btn-ghost">← Volver</Link>
      </div>
      <div className="grid two-cols">
        <form className="card" onSubmit={submit} noValidate>
          {error && <div className="alert alert-danger">{error}</div>}
          <fieldset className="field">
            <legend className="field-label">Tipo</legend>
            <div className="segmented">
              {['INGRESO', 'GASTO'].map((t) => (
                <label key={t} className={form.tipo === t ? 'selected' : ''}>
                  <input type="radio" name="tipo" value={t} checked={form.tipo === t}
                         onChange={() => setForm({ ...form, tipo: t, categoryId: '' })} />
                  {t === 'INGRESO' ? 'Ingreso' : 'Gasto'}
                </label>
              ))}
            </div>
          </fieldset>
          <Field label="Categoría" error={errors.categoryId}>
            <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })}>
              <option value="">Selecciona…</option>
              {options.map((c) => <option key={c.id} value={c.id}>{c.nombre}{c.esDefault ? '' : ' (personal)'}</option>)}
            </select>
          </Field>
          <Field label={`Monto (${user.moneda})`} error={errors.monto}>
            <input inputMode="decimal" placeholder="35000" value={form.monto}
                   onChange={(e) => setForm({ ...form, monto: e.target.value.replace(',', '.') })} />
          </Field>
          <Field label="Fecha" error={errors.fecha}>
            <input type="date" max={todayIso()} value={form.fecha} onChange={(e) => setForm({ ...form, fecha: e.target.value })} />
          </Field>
          <Field label="Descripción" error={errors.descripcion}>
            <textarea rows={3} maxLength={255} placeholder="Almuerzo en la universidad" value={form.descripcion}
                      onChange={(e) => setForm({ ...form, descripcion: e.target.value })} />
          </Field>
          <button className="btn btn-primary" disabled={sending}>{sending ? 'Guardando…' : 'Guardar'}</button>
          <p className="small muted">¿No encuentras la categoría? <Link to="/categorias">Crea una personal</Link>.</p>
        </form>

        <aside className="card card-muted">
          <h2>Últimos movimientos</h2>
          {recent.length === 0 ? <p className="muted">Sin movimientos aún.</p> : (
            <ul className="simple-list">
              {recent.map((t) => (
                <li key={t.id}>
                  {t.tipo === 'INGRESO' ? 'Ingreso' : 'Gasto'} · {t.categoryNombre} ·{' '}
                  <strong className={t.tipo === 'INGRESO' ? 'positive' : 'negative'}>{money(t.monto, user.moneda)}</strong>
                </li>
              ))}
            </ul>
          )}
        </aside>
      </div>
    </section>
  );
}
