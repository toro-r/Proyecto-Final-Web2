import { useCallback, useEffect, useState } from 'react';
import { errorMessage, fieldErrors } from '../api/client.js';
import { budgetApi, categoryApi } from '../api/services.js';
import AlertList from '../components/AlertList.jsx';
import Field from '../components/Field.jsx';
import Loader from '../components/Loader.jsx';
import Modal from '../components/Modal.jsx';
import MonthPicker from '../components/MonthPicker.jsx';
import ProgressBar from '../components/ProgressBar.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { money, MONTHS, percent } from '../utils/format.js';

/** RF-06 / M4: límites mensuales globales o por categoría y consumo frente al límite. */
export default function Budgets() {
  const { user } = useAuth();
  const toast = useToast();
  const now = new Date();
  const [period, setPeriod] = useState({ mes: now.getMonth() + 1, anio: now.getFullYear() });
  const [items, setItems] = useState(null);
  const [alerts, setAlerts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [editing, setEditing] = useState(null); // null | {} (nuevo) | budget
  const [error, setError] = useState('');

  const load = useCallback(() => {
    setError('');
    Promise.all([budgetApi.list(period.mes, period.anio), budgetApi.alerts(period.mes, period.anio)])
      .then(([b, a]) => { setItems(b); setAlerts(a); })
      .catch((e) => { setError(errorMessage(e)); setItems([]); });
  }, [period]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { categoryApi.list('GASTO').then(setCategories).catch(() => {}); }, []);

  const remove = async (b) => {
    if (!window.confirm(`¿Eliminar el presupuesto de ${b.global ? 'gasto global' : b.categoryNombre}?`)) return;
    try { await budgetApi.remove(b.id); toast('Presupuesto eliminado'); load(); }
    catch (e) { toast(errorMessage(e), 'error'); }
  };

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Presupuestos</h1>
          <p className="muted">Alertas al llegar al {user.umbralAlerta}% del límite (configurable en tu perfil).</p>
        </div>
        <div className="row gap">
          <MonthPicker mes={period.mes} anio={period.anio} onChange={(mes, anio) => setPeriod({ mes, anio })} />
          <button className="btn btn-primary" onClick={() => setEditing({})}>+ Nuevo presupuesto</button>
        </div>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}
      <AlertList alerts={alerts} />

      <div className="card">
        <h2>Presupuesto mensual: {MONTHS[period.mes - 1]} {period.anio}</h2>
        {!items ? <Loader /> : items.length === 0 ? (
          <p className="muted">No hay presupuestos para este mes. Crea uno global o por categoría.</p>
        ) : items.map((b) => (
          <div key={b.id} className="budget-row">
            <div className="row-between">
              <div>
                <strong>{b.global ? 'Gasto total del mes' : b.categoryNombre}</strong>
                {b.global && <span className="badge">Global</span>}
                <div className="small muted">
                  {money(b.gastado, user.moneda)} de {money(b.limite, user.moneda)} ·{' '}
                  {Number(b.disponible) >= 0
                    ? `quedan ${money(b.disponible, user.moneda)}`
                    : `excedido en ${money(-Number(b.disponible), user.moneda)}`}
                </div>
              </div>
              <div className="row gap">
                <strong className={`pct pct-${b.estadoAlerta.toLowerCase()}`}>{percent(b.porcentaje)}</strong>
                <button className="btn btn-small" onClick={() => setEditing(b)}>Editar</button>
                <button className="btn btn-small btn-danger" onClick={() => remove(b)}>Eliminar</button>
              </div>
            </div>
            <ProgressBar value={b.porcentaje} level={b.estadoAlerta} label={b.categoryNombre || 'Global'} />
          </div>
        ))}
      </div>

      {editing && (
        <BudgetModal budget={editing} period={period} categories={categories}
                     onClose={() => setEditing(null)}
                     onSaved={() => { setEditing(null); load(); }} />
      )}
    </section>
  );
}

function BudgetModal({ budget, period, categories, onClose, onSaved }) {
  const toast = useToast();
  const isNew = !budget.id;
  const [form, setForm] = useState({
    periodoMes: budget.periodoMes ?? period.mes,
    periodoAnio: budget.periodoAnio ?? period.anio,
    limite: budget.limite != null ? String(budget.limite) : '',
    categoryId: budget.categoryId != null ? String(budget.categoryId) : '',
  });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    if (!form.limite || Number(form.limite) <= 0) { setErrors({ limite: 'El límite debe ser mayor que cero' }); return; }
    const body = { ...form, limite: form.limite, categoryId: form.categoryId ? Number(form.categoryId) : null };
    try {
      if (isNew) await budgetApi.create(body); else await budgetApi.update(budget.id, body);
      toast(isNew ? 'Presupuesto creado' : 'Presupuesto actualizado');
      onSaved();
    } catch (err) { setErrors(fieldErrors(err)); setError(errorMessage(err)); }
  };

  return (
    <Modal title={isNew ? 'Nuevo presupuesto' : 'Editar presupuesto'} onClose={onClose}>
      <form onSubmit={submit} noValidate>
        {error && <div className="alert alert-danger">{error}</div>}
        <Field label="Aplica a" error={errors.categoryId}>
          <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })}>
            <option value="">Todos los gastos (global)</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
          </select>
        </Field>
        <div className="grid two-cols tight">
          <Field label="Mes" error={errors.periodoMes}>
            <select value={form.periodoMes} onChange={(e) => setForm({ ...form, periodoMes: Number(e.target.value) })}>
              {MONTHS.map((m, i) => <option key={m} value={i + 1}>{m}</option>)}
            </select>
          </Field>
          <Field label="Año" error={errors.periodoAnio}>
            <input type="number" min="2000" max="2100" value={form.periodoAnio}
                   onChange={(e) => setForm({ ...form, periodoAnio: Number(e.target.value) })} />
          </Field>
        </div>
        <Field label="Límite" error={errors.limite}>
          <input inputMode="decimal" placeholder="400000" value={form.limite}
                 onChange={(e) => setForm({ ...form, limite: e.target.value.replace(',', '.') })} />
        </Field>
        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancelar</button>
          <button className="btn btn-primary">Guardar</button>
        </div>
      </form>
    </Modal>
  );
}
