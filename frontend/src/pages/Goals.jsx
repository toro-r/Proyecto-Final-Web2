import { useCallback, useEffect, useState } from 'react';
import { errorMessage, fieldErrors } from '../api/client.js';
import { goalApi } from '../api/services.js';
import Field from '../components/Field.jsx';
import Loader from '../components/Loader.jsx';
import Modal from '../components/Modal.jsx';
import ProgressBar from '../components/ProgressBar.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { dateLabel, money, percent, todayIso } from '../utils/format.js';

const STATUS = { ACTIVA: 'Activa', COMPLETADA: 'Completada', CANCELADA: 'Cancelada' };

/** RF-07 / M4: metas de ahorro con aportes. */
export default function Goals() {
  const { user } = useAuth();
  const toast = useToast();
  const [goals, setGoals] = useState(null);
  const [editing, setEditing] = useState(null);
  const [contributing, setContributing] = useState(null);
  const [history, setHistory] = useState(null);
  const [error, setError] = useState('');
  const cur = user.moneda;

  const load = useCallback(() => {
    goalApi.list().then(setGoals).catch((e) => { setError(errorMessage(e)); setGoals([]); });
  }, []);
  useEffect(() => { load(); }, [load]);

  const remove = async (g) => {
    if (!window.confirm(`¿Eliminar la meta "${g.nombre}" y todos sus aportes?`)) return;
    try { await goalApi.remove(g.id); toast('Meta eliminada'); load(); }
    catch (e) { toast(errorMessage(e), 'error'); }
  };

  const totalAhorrado = (goals || []).reduce((a, g) => a + Number(g.acumulado), 0);

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Metas de ahorro</h1>
          <p className="muted">Total ahorrado en metas: <strong>{money(totalAhorrado, cur)}</strong></p>
        </div>
        <button className="btn btn-primary" onClick={() => setEditing({})}>+ Nueva meta</button>
      </div>
      {error && <div className="alert alert-danger">{error}</div>}

      {!goals ? <Loader /> : goals.length === 0 ? (
        <div className="card empty">Aún no tienes metas. ¡Crea la primera y empieza a ahorrar!</div>
      ) : (
        <div className="grid cards-grid">
          {goals.map((g) => (
            <article key={g.id} className={`card goal-card status-${g.estado.toLowerCase()}`}>
              <div className="row-between">
                <h2>{g.nombre}</h2>
                <span className={`badge ${g.estado === 'COMPLETADA' ? 'badge-green' : g.estado === 'CANCELADA' ? 'badge-gray' : ''}`}>{STATUS[g.estado]}</span>
              </div>
              <p className="goal-summary">
                Meta: <strong>{money(g.montoObjetivo, cur)}</strong> | Acumulado: <strong>{money(g.acumulado, cur)}</strong> | Avance: <strong>{percent(g.avance)}</strong>
              </p>
              <ProgressBar value={g.avance} label={g.nombre} />
              <p className="small muted">
                Fecha límite: {dateLabel(g.fechaLimite)}
                {g.estado === 'ACTIVA' && ` · faltan ${money(g.faltante, cur)} · ${g.diasRestantes} días`}
              </p>
              <div className="row gap wrap">
                {g.estado === 'ACTIVA' && <button className="btn btn-small btn-primary" onClick={() => setContributing(g)}>+ Aporte</button>}
                <button className="btn btn-small" onClick={() => setHistory(g)}>Aportes</button>
                <button className="btn btn-small" onClick={() => setEditing(g)}>Editar</button>
                <button className="btn btn-small btn-danger" onClick={() => remove(g)}>Eliminar</button>
              </div>
            </article>
          ))}
        </div>
      )}

      {editing && <GoalModal goal={editing} cur={cur} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); load(); }} />}
      {contributing && <ContributionModal goal={contributing} cur={cur} onClose={() => setContributing(null)}
                                          onSaved={(g) => { setContributing(null); load(); if (g.estado === 'COMPLETADA') toast(`🎉 ¡Completaste la meta "${g.nombre}"!`); }} />}
      {history && <HistoryModal goal={history} cur={cur} onClose={() => setHistory(null)} onChanged={load} />}
    </section>
  );
}

function GoalModal({ goal, cur, onClose, onSaved }) {
  const toast = useToast();
  const isNew = !goal.id;
  const [form, setForm] = useState({
    nombre: goal.nombre || '',
    montoObjetivo: goal.montoObjetivo != null ? String(goal.montoObjetivo) : '',
    fechaLimite: goal.fechaLimite || '',
    estado: goal.estado || 'ACTIVA',
  });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    const v = {};
    if (!form.nombre.trim()) v.nombre = 'El nombre es obligatorio';
    if (!form.montoObjetivo || Number(form.montoObjetivo) <= 0) v.montoObjetivo = 'El monto debe ser mayor que cero';
    else if (!isNew && Number(form.montoObjetivo) < Number(goal.acumulado)) {
      v.montoObjetivo = `El monto objetivo no puede ser menor que lo ya aportado (${money(goal.acumulado, cur)}).`;
    }
    if (!form.fechaLimite) v.fechaLimite = 'La fecha límite es obligatoria';
    else if (isNew && form.fechaLimite < todayIso()) v.fechaLimite = 'La fecha no puede estar en el pasado';
    setErrors(v);
    if (Object.keys(v).length) return;
    try {
      if (isNew) await goalApi.create(form); else await goalApi.update(goal.id, form);
      toast(isNew ? 'Meta creada' : 'Meta actualizada');
      onSaved();
    } catch (err) {
      const campos = fieldErrors(err);
      setErrors(campos);
      // Si el error es de un campo, se muestra bajo ese campo (sin repetirlo arriba)
      setError(Object.keys(campos).length ? '' : errorMessage(err));
    }
  };

  return (
    <Modal title={isNew ? 'Nueva meta de ahorro' : 'Editar meta'} onClose={onClose}>
      <form onSubmit={submit} noValidate>
        {error && <div className="alert alert-danger">{error}</div>}
        <Field label="Nombre" error={errors.nombre}>
          <input placeholder="Fondo de emergencia" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} />
        </Field>
        <Field label="Monto objetivo" error={errors.montoObjetivo}>
          <input inputMode="decimal" placeholder="500000" value={form.montoObjetivo}
                 onChange={(e) => { setForm({ ...form, montoObjetivo: e.target.value.replace(',', '.') }); setErrors({ ...errors, montoObjetivo: undefined }); }} />
        </Field>
        <Field label="Fecha límite" error={errors.fechaLimite}>
          <input type="date" min={isNew ? todayIso() : undefined} value={form.fechaLimite}
                 onChange={(e) => setForm({ ...form, fechaLimite: e.target.value })} />
        </Field>
        {!isNew && (
          <Field label="Estado" hint="Completada se asigna automáticamente al alcanzar el objetivo.">
            <select value={form.estado === 'CANCELADA' ? 'CANCELADA' : 'ACTIVA'} onChange={(e) => setForm({ ...form, estado: e.target.value })}>
              <option value="ACTIVA">Activa / completada</option>
              <option value="CANCELADA">Cancelada</option>
            </select>
          </Field>
        )}
        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancelar</button>
          <button className="btn btn-primary">Guardar</button>
        </div>
      </form>
    </Modal>
  );
}

function ContributionModal({ goal, cur, onClose, onSaved }) {
  const toast = useToast();
  const [form, setForm] = useState({ monto: '', fecha: todayIso(), nota: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (!form.monto || Number(form.monto) <= 0) { setErrors({ monto: 'El monto debe ser mayor que cero' }); return; }
    // Regla: la suma de los aportes nunca supera la meta. El backend también lo valida.
    if (Number(form.monto) > Number(goal.faltante)) {
      setErrors({ monto: `El aporte supera el valor de la meta. Puedes aportar máximo ${money(goal.faltante, cur)}.` });
      return;
    }
    try {
      const g = await goalApi.addContribution(goal.id, { ...form, nota: form.nota || null });
      toast('Aporte registrado');
      onSaved(g);
    } catch (err) {
      const campos = fieldErrors(err);
      setErrors(campos);
      setError(Object.keys(campos).length ? '' : errorMessage(err));
    }
  };

  return (
    <Modal title={`Aporte a "${goal.nombre}"`} onClose={onClose}>
      <form onSubmit={submit} noValidate>
        <p className="muted">Faltan {money(goal.faltante, cur)} para completar la meta.</p>
        {error && <div className="alert alert-danger">{error}</div>}
        <Field label="Monto" error={errors.monto} hint={`Máximo ${money(goal.faltante, cur)}`}>
          <input inputMode="decimal" autoFocus value={form.monto}
                 onChange={(e) => { setForm({ ...form, monto: e.target.value.replace(',', '.') }); setErrors({ ...errors, monto: undefined }); }} />
        </Field>
        <Field label="Fecha" error={errors.fecha}>
          <input type="date" max={todayIso()} value={form.fecha} onChange={(e) => setForm({ ...form, fecha: e.target.value })} />
        </Field>
        <Field label="Nota (opcional)" error={errors.nota}>
          <input maxLength={255} value={form.nota} onChange={(e) => setForm({ ...form, nota: e.target.value })} />
        </Field>
        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancelar</button>
          <button className="btn btn-primary">Registrar aporte</button>
        </div>
      </form>
    </Modal>
  );
}

function HistoryModal({ goal, cur, onClose, onChanged }) {
  const toast = useToast();
  const [items, setItems] = useState(null);
  const load = useCallback(() => goalApi.contributions(goal.id).then(setItems).catch(() => setItems([])), [goal.id]);
  useEffect(() => { load(); }, [load]);

  const remove = async (c) => {
    if (!window.confirm(`¿Eliminar el aporte de ${money(c.monto, cur)}?`)) return;
    try { await goalApi.removeContribution(goal.id, c.id); toast('Aporte eliminado'); load(); onChanged(); }
    catch (e) { toast(errorMessage(e), 'error'); }
  };

  return (
    <Modal title={`Aportes de "${goal.nombre}"`} onClose={onClose}>
      {!items ? <Loader /> : items.length === 0 ? <p className="muted">Sin aportes todavía.</p> : (
        <ul className="tx-list">
          {items.map((c) => (
            <li key={c.id}>
              <div className="grow">
                <strong>{money(c.monto, cur)}</strong>
                <small className="muted">{dateLabel(c.fecha)}{c.nota ? ` · ${c.nota}` : ''}</small>
              </div>
              <button className="btn btn-small btn-danger" onClick={() => remove(c)}>Eliminar</button>
            </li>
          ))}
        </ul>
      )}
    </Modal>
  );
}
