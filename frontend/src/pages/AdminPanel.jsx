import { useCallback, useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { errorMessage, fieldErrors } from '../api/client.js';
import { adminApi } from '../api/services.js';
import CategoryForm from '../components/CategoryForm.jsx';
import Field from '../components/Field.jsx';
import Loader from '../components/Loader.jsx';
import Modal from '../components/Modal.jsx';
import StatCard from '../components/StatCard.jsx';
import { useToast } from '../context/ToastContext.jsx';

/** Panel del administrador: métricas agregadas (sin datos financieros privados), categorías base y retos. */
export default function AdminPanel() {
  const toast = useToast();
  const [metrics, setMetrics] = useState(null);
  const [categories, setCategories] = useState([]);
  const [challenges, setChallenges] = useState([]);
  const [editing, setEditing] = useState(null);
  const [newChallenge, setNewChallenge] = useState(false);

  const load = useCallback(() => {
    adminApi.metrics().then(setMetrics).catch(() => {});
    adminApi.categories().then(setCategories).catch(() => {});
    adminApi.challenges().then(setChallenges).catch(() => {});
  }, []);
  useEffect(() => { load(); }, [load]);

  const saveCategory = async (form) => {
    if (editing.id) await adminApi.updateCategory(editing.id, form); else await adminApi.createCategory(form);
    toast(editing.id ? 'Categoría base actualizada' : 'Categoría base creada');
    setEditing(null);
    load();
  };

  const removeCategory = async (c) => {
    if (!window.confirm(`¿Eliminar la categoría base "${c.nombre}"?`)) return;
    try { await adminApi.removeCategory(c.id); toast('Categoría eliminada'); load(); }
    catch (e) { toast(errorMessage(e), 'error'); }
  };

  const deactivate = async (c) => {
    if (!window.confirm(`¿Desactivar el reto "${c.nombre}"?`)) return;
    try { await adminApi.removeChallenge(c.id); toast('Reto desactivado'); load(); }
    catch (e) { toast(errorMessage(e), 'error'); }
  };

  if (!metrics) return <Loader />;

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Panel de administración</h1>
          <p className="muted">Métricas generales del sistema. Por privacidad no se muestran montos ni datos de usuarios.</p>
        </div>
      </div>

      <div className="grid stats-grid">
        <StatCard title="Usuarios registrados" value={metrics.totalUsuarios} hint={`${metrics.usuariosNuevosMes} nuevos este mes`} />
        <StatCard title="Usuarios activos (mes)" value={metrics.usuariosActivosMes} />
        <StatCard title="Movimientos registrados" value={metrics.totalMovimientos} hint={`${metrics.movimientosMes} este mes`} />
        <StatCard title="Metas" value={metrics.totalMetas} hint={`${metrics.metasCompletadas} completadas`} />
      </div>

      <div className="card">
        <h2>Movimientos registrados por mes</h2>
        <ResponsiveContainer width="100%" height={240}>
          <BarChart data={metrics.movimientosPorMes}>
            <CartesianGrid strokeDasharray="3 3" vertical={false} />
            <XAxis dataKey="etiqueta" />
            <YAxis allowDecimals={false} width={40} />
            <Tooltip />
            <Bar dataKey="cantidad" name="Movimientos" fill="#0F766E" radius={[6, 6, 0, 0]} />
          </BarChart>
        </ResponsiveContainer>
      </div>

      <div className="grid two-cols">
        <div className="card">
          <div className="card-header">
            <h2>Categorías base ({metrics.categoriasBase})</h2>
            <button className="btn btn-small btn-primary" onClick={() => setEditing({})}>+ Nueva</button>
          </div>
          <ul className="tx-list">
            {categories.map((c) => (
              <li key={c.id}>
                <span className="dot" style={{ background: c.color }} />
                <div className="grow"><strong>{c.nombre}</strong><small className="muted">{c.tipo === 'GASTO' ? 'Gasto' : 'Ingreso'}</small></div>
                <button className="btn btn-small" onClick={() => setEditing(c)}>Editar</button>
                <button className="btn btn-small btn-danger" onClick={() => removeCategory(c)}>Eliminar</button>
              </li>
            ))}
          </ul>
        </div>

        <div className="card">
          <div className="card-header">
            <h2>Retos ({metrics.retosActivos} activos)</h2>
            <button className="btn btn-small btn-primary" onClick={() => setNewChallenge(true)}>+ Nuevo</button>
          </div>
          <ul className="tx-list">
            {challenges.map((c) => (
              <li key={c.id}>
                <div className="grow"><strong>{c.nombre}</strong><small className="muted">{c.descripcion}</small></div>
                <button className="btn btn-small btn-danger" onClick={() => deactivate(c)}>Desactivar</button>
              </li>
            ))}
          </ul>
        </div>
      </div>

      {editing && <CategoryForm category={editing} onSubmit={saveCategory} onClose={() => setEditing(null)} />}
      {newChallenge && (
        <ChallengeModal categories={categories.filter((c) => c.tipo === 'GASTO')}
                        onClose={() => setNewChallenge(false)}
                        onSaved={() => { setNewChallenge(false); load(); toast('Reto creado'); }} />
      )}
    </section>
  );
}

function ChallengeModal({ categories, onClose, onSaved }) {
  const [form, setForm] = useState({ nombre: '', descripcion: '', tipo: 'AHORRAR_MONTO', montoObjetivo: '', duracionDias: 30, categoryId: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    try {
      await adminApi.createChallenge({
        ...form,
        duracionDias: Number(form.duracionDias),
        categoryId: form.tipo === 'LIMITAR_GASTO_CATEGORIA' && form.categoryId ? Number(form.categoryId) : null,
      });
      onSaved();
    } catch (err) { setErrors(fieldErrors(err)); setError(errorMessage(err)); }
  };

  return (
    <Modal title="Nuevo reto" onClose={onClose}>
      <form onSubmit={submit} noValidate>
        {error && <div className="alert alert-danger">{error}</div>}
        <Field label="Nombre" error={errors.nombre}><input value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} /></Field>
        <Field label="Descripción" error={errors.descripcion}><input value={form.descripcion} onChange={(e) => setForm({ ...form, descripcion: e.target.value })} /></Field>
        <Field label="Tipo" error={errors.tipo}>
          <select value={form.tipo} onChange={(e) => setForm({ ...form, tipo: e.target.value })}>
            <option value="AHORRAR_MONTO">Ahorrar un monto</option>
            <option value="LIMITAR_GASTO_CATEGORIA">Limitar gasto en una categoría</option>
          </select>
        </Field>
        {form.tipo === 'LIMITAR_GASTO_CATEGORIA' && (
          <Field label="Categoría" error={errors.categoryId}>
            <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })}>
              <option value="">Selecciona…</option>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
            </select>
          </Field>
        )}
        <div className="grid two-cols tight">
          <Field label="Monto objetivo" error={errors.montoObjetivo}>
            <input inputMode="decimal" value={form.montoObjetivo} onChange={(e) => setForm({ ...form, montoObjetivo: e.target.value.replace(',', '.') })} />
          </Field>
          <Field label="Duración (días)" error={errors.duracionDias}>
            <input type="number" min="1" max="365" value={form.duracionDias} onChange={(e) => setForm({ ...form, duracionDias: e.target.value })} />
          </Field>
        </div>
        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancelar</button>
          <button className="btn btn-primary">Crear reto</button>
        </div>
      </form>
    </Modal>
  );
}
