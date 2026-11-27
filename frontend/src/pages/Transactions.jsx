import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { errorMessage } from '../api/client.js';
import { categoryApi, transactionApi } from '../api/services.js';
import Loader from '../components/Loader.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { dateLabel, money, monthRange } from '../utils/format.js';

/** RF-04: consultar, filtrar, editar y eliminar movimientos propios. */
export default function Transactions() {
  const { user } = useAuth();
  const toast = useToast();
  const now = new Date();
  const initial = monthRange(now.getFullYear(), now.getMonth() + 1);
  const [filters, setFilters] = useState({ ...initial, tipo: '', categoryId: '', q: '' });
  const [items, setItems] = useState(null);
  const [categories, setCategories] = useState([]);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    const params = Object.fromEntries(Object.entries(filters).filter(([, v]) => v !== ''));
    setError('');
    transactionApi.list(params).then(setItems).catch((e) => { setError(errorMessage(e)); setItems([]); });
  }, [filters]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { categoryApi.list().then(setCategories).catch(() => {}); }, []);

  const totals = useMemo(() => {
    const sum = (tipo) => (items || []).filter((t) => t.tipo === tipo).reduce((a, t) => a + Number(t.monto), 0);
    const ing = sum('INGRESO');
    const gas = sum('GASTO');
    return { ing, gas, bal: ing - gas };
  }, [items]);

  const remove = async (t) => {
    if (!window.confirm(`¿Eliminar el movimiento "${t.descripcion || t.categoryNombre}" por ${money(t.monto, user.moneda)}?`)) return;
    try {
      await transactionApi.remove(t.id);
      toast('Movimiento eliminado');
      load();
    } catch (e) {
      toast(errorMessage(e), 'error');
    }
  };

  const set = (k) => (e) => setFilters({ ...filters, [k]: e.target.value });
  const visibleCategories = categories.filter((c) => !filters.tipo || c.tipo === filters.tipo);

  return (
    <section>
      <div className="page-header">
        <h1>Movimientos</h1>
        <Link to="/movimientos/nuevo" className="btn btn-primary">+ Registrar movimiento</Link>
      </div>

      <div className="card filters">
        <label>Desde<input type="date" value={filters.desde} onChange={set('desde')} /></label>
        <label>Hasta<input type="date" value={filters.hasta} onChange={set('hasta')} /></label>
        <label>Tipo
          <select value={filters.tipo} onChange={(e) => setFilters({ ...filters, tipo: e.target.value, categoryId: '' })}>
            <option value="">Todos</option>
            <option value="INGRESO">Ingresos</option>
            <option value="GASTO">Gastos</option>
          </select>
        </label>
        <label>Categoría
          <select value={filters.categoryId} onChange={set('categoryId')}>
            <option value="">Todas</option>
            {visibleCategories.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
          </select>
        </label>
        <label className="grow">Buscar<input placeholder="Descripción…" value={filters.q} onChange={set('q')} /></label>
        <button className="btn btn-ghost" onClick={() => setFilters({ ...initial, tipo: '', categoryId: '', q: '' })}>Limpiar</button>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}

      <div className="summary-strip">
        <span>Ingresos: <strong className="positive">{money(totals.ing, user.moneda)}</strong></span>
        <span>Gastos: <strong className="negative">{money(totals.gas, user.moneda)}</strong></span>
        <span>Balance: <strong className={totals.bal >= 0 ? 'positive' : 'negative'}>{money(totals.bal, user.moneda)}</strong></span>
      </div>

      {!items ? <Loader /> : items.length === 0 ? (
        <div className="card empty">No hay movimientos para los filtros seleccionados.</div>
      ) : (
        <div className="card table-wrap">
          <table className="table">
            <thead>
              <tr><th>Fecha</th><th>Descripción</th><th>Categoría</th><th>Tipo</th><th className="right">Monto</th><th /></tr>
            </thead>
            <tbody>
              {items.map((t) => (
                <tr key={t.id}>
                  <td data-label="Fecha">{dateLabel(t.fecha)}</td>
                  <td data-label="Descripción">{t.descripcion || <span className="muted">—</span>}</td>
                  <td data-label="Categoría"><span className="dot" style={{ background: t.categoryColor }} />{t.categoryNombre}</td>
                  <td data-label="Tipo"><span className={`badge ${t.tipo === 'INGRESO' ? 'badge-green' : 'badge-red'}`}>{t.tipo === 'INGRESO' ? 'Ingreso' : 'Gasto'}</span></td>
                  <td data-label="Monto" className={`right amount ${t.tipo === 'INGRESO' ? 'positive' : 'negative'}`}>
                    {t.tipo === 'INGRESO' ? '+' : '−'}{money(t.monto, user.moneda)}
                  </td>
                  <td className="actions">
                    <Link to={`/movimientos/${t.id}/editar`} className="btn btn-small">Editar</Link>
                    <button className="btn btn-small btn-danger" onClick={() => remove(t)}>Eliminar</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
