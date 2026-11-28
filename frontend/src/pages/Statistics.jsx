import { useEffect, useState } from 'react';
import {
  Bar, BarChart, CartesianGrid, Cell, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { errorMessage } from '../api/client.js';
import { statsApi } from '../api/services.js';
import BudgetVsSpendingChart from '../components/BudgetVsSpendingChart.jsx';
import Loader from '../components/Loader.jsx';
import StatCard from '../components/StatCard.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { dateLabel, money, monthRange, percent, toIso } from '../utils/format.js';

const PRESETS = {
  mes: 'Este mes',
  anterior: 'Mes anterior',
  trimestre: 'Últimos 3 meses',
  anio: 'Este año',
  personalizado: 'Personalizado',
};

function presetRange(key) {
  const now = new Date();
  const y = now.getFullYear();
  const m = now.getMonth() + 1;
  switch (key) {
    case 'anterior': return monthRange(m === 1 ? y - 1 : y, m === 1 ? 12 : m - 1);
    case 'trimestre': return { desde: toIso(new Date(y, m - 3, 1)), hasta: monthRange(y, m).hasta };
    case 'anio': return { desde: `${y}-01-01`, hasta: `${y}-12-31` };
    default: return monthRange(y, m);
  }
}

const compact = (v) => new Intl.NumberFormat('es-CO', { notation: 'compact', maximumFractionDigits: 1 }).format(v);

/** RF-08 / M5: ingresos, gastos, balance y distribución de gastos por categoría y periodo. */
export default function Statistics() {
  const { user } = useAuth();
  const cur = user.moneda;
  const [preset, setPreset] = useState('mes');
  const [range, setRange] = useState(presetRange('mes'));
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!range.desde || !range.hasta) return;
    setError('');
    statsApi.summary(range).then(setData).catch((e) => setError(errorMessage(e)));
  }, [range]);

  const choose = (key) => {
    setPreset(key);
    if (key !== 'personalizado') setRange(presetRange(key));
  };

  const gastos = (data?.gastosPorCategoria || []).map((c) => ({ ...c, total: Number(c.total) }));
  const tendencia = (data?.tendencia || []).map((p) => ({
    ...p, ingresos: Number(p.ingresos), gastos: Number(p.gastos), balance: Number(p.balance),
    // null = el mes no tiene presupuesto (no se dibuja barra)
    presupuesto: p.presupuesto == null ? null : Number(p.presupuesto),
  }));

  return (
    <section>
      <div className="page-header">
        <h1>Estadísticas y análisis</h1>
      </div>

      <div className="card filters">
        <div className="chips">
          {Object.entries(PRESETS).map(([k, label]) => (
            <button key={k} className={`chip ${preset === k ? 'active' : ''}`} onClick={() => choose(k)}>{label}</button>
          ))}
        </div>
        {preset === 'personalizado' && (
          <>
            <label>Desde<input type="date" value={range.desde} onChange={(e) => setRange({ ...range, desde: e.target.value })} /></label>
            <label>Hasta<input type="date" value={range.hasta} onChange={(e) => setRange({ ...range, hasta: e.target.value })} /></label>
          </>
        )}
      </div>

      {error && <div className="alert alert-danger">{error}</div>}
      {!data ? <Loader /> : (
        <>
          <p className="muted">Periodo: {dateLabel(data.desde)} – {dateLabel(data.hasta)}</p>
          <div className="grid stats-grid">
            <StatCard title="Ingresos" value={money(data.ingresos, cur)} tone="positive" />
            <StatCard title="Gastos" value={money(data.gastos, cur)} tone="negative" />
            <StatCard title="Ahorro neto" value={money(data.balance, cur)} tone={Number(data.balance) >= 0 ? 'positive' : 'negative'} />
            <StatCard title="Tasa de ahorro" value={percent(data.tasaAhorro)} hint="Balance / ingresos" />
          </div>

          <div className="grid two-cols wide-left">
            <div className="card">
              <h2>Gastos por categoría</h2>
              {gastos.length === 0 ? <p className="muted">Sin gastos en el periodo.</p> : (
                <ResponsiveContainer width="100%" height={300}>
                  <BarChart data={gastos} margin={{ top: 10, right: 10, left: 0, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} />
                    <XAxis dataKey="nombre" tick={{ fontSize: 12 }} />
                    <YAxis tickFormatter={compact} width={60} />
                    <Tooltip formatter={(v) => money(v, cur)} />
                    <Bar dataKey="total" name="Gasto" radius={[6, 6, 0, 0]}>
                      {gastos.map((c) => <Cell key={c.categoryId} fill={c.color || '#6B7280'} />)}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              )}
            </div>
            <div className="card">
              <h2>Balance</h2>
              <p>Ingresos: <strong className="positive">{money(data.ingresos, cur)}</strong></p>
              <p>Gastos: <strong className="negative">{money(data.gastos, cur)}</strong></p>
              <h3>Ahorro neto</h3>
              <p className={`big-number ${Number(data.balance) >= 0 ? 'positive' : 'negative'}`}>{money(data.balance, cur)}</p>
              {gastos.length > 0 && (
                <>
                  <h3>Mayor gasto</h3>
                  <p>{gastos[0].nombre} · {money(gastos[0].total, cur)} ({percent(gastos[0].porcentaje)})</p>
                </>
              )}
            </div>
          </div>

          <div className="card">
            <h2>Presupuesto vs. gasto por categoría</h2>
            <p className="small muted">
              Gasto de cada categoría frente a su presupuesto, en los meses del periodo que tienen presupuesto.
            </p>
            <BudgetVsSpendingChart items={data.presupuestoPorCategoria} currency={cur} />
          </div>

          <div className="card">
            <h2>Presupuesto, ingresos y gastos por mes</h2>
            <p className="small muted">
              Meses del periodo seleccionado. Presupuesto = el global del mes; si no hay global, la suma de los
              presupuestos por categoría.
            </p>
            <ResponsiveContainer width="100%" height={320}>
              <BarChart data={tendencia} margin={{ top: 10, right: 10, left: 0, bottom: 0 }} barGap={2} barCategoryGap="20%">
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="etiqueta" tick={{ fontSize: 12 }} />
                <YAxis tickFormatter={compact} width={55} />
                <Tooltip formatter={(v) => (v == null ? 'Sin presupuesto' : money(v, cur))} cursor={{ fillOpacity: 0.08 }} />
                <Legend />
                {/* Orden por mes: ingresos, presupuesto y gastos (también en la leyenda y el tooltip) */}
                <Bar dataKey="ingresos" name="Ingresos" fill="#16A34A" radius={[4, 4, 0, 0]} maxBarSize={28} />
                <Bar dataKey="presupuesto" name="Presupuesto" fill="#B8C4C1" radius={[4, 4, 0, 0]} maxBarSize={28} />
                <Bar dataKey="gastos" name="Gastos" fill="#DC2626" radius={[4, 4, 0, 0]} maxBarSize={28} />
              </BarChart>
            </ResponsiveContainer>
          </div>

          <div className="card table-wrap">
            <h2>Distribución de gastos</h2>
            {gastos.length === 0 ? <p className="muted">Sin datos.</p> : (
              <table className="table">
                <thead><tr><th>Categoría</th><th className="right">Total</th><th className="right">% del gasto</th></tr></thead>
                <tbody>
                  {gastos.map((c) => (
                    <tr key={c.categoryId}>
                      <td><span className="dot" style={{ background: c.color }} />{c.nombre}</td>
                      <td className="right">{money(c.total, cur)}</td>
                      <td className="right">{percent(c.porcentaje)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </>
      )}
    </section>
  );
}
