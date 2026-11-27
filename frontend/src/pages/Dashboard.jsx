import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';
import { errorMessage } from '../api/client.js';
import { statsApi } from '../api/services.js';
import AlertList from '../components/AlertList.jsx';
import Loader from '../components/Loader.jsx';
import ProgressBar from '../components/ProgressBar.jsx';
import StatCard from '../components/StatCard.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { dateLabel, money, MONTHS, percent } from '../utils/format.js';

/** M2. Dashboard financiero: balance, ingresos, gastos y avance de objetivos. */
export default function Dashboard() {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const cur = user.moneda;

  useEffect(() => {
    statsApi.dashboard().then(setData).catch((e) => setError(errorMessage(e)));
  }, []);

  if (error) return <div className="alert alert-danger">{error}</div>;
  if (!data) return <Loader />;

  const balancePositive = Number(data.balanceMes) >= 0;

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Hola, {user.nombre.split(' ')[0]} 👋</h1>
          <p className="muted">Resumen de {MONTHS[data.mes - 1].toLowerCase()} {data.anio}</p>
        </div>
        <Link to="/movimientos/nuevo" className="btn btn-primary">+ Registrar movimiento</Link>
      </div>

      <AlertList alerts={data.alertas} />

      <div className="grid stats-grid">
        <StatCard title="Balance del mes" value={money(data.balanceMes, cur)} tone={balancePositive ? 'positive' : 'negative'} />
        <StatCard title="Ingresos" value={money(data.ingresosMes, cur)} tone="positive" />
        <StatCard title="Gastos" value={money(data.gastosMes, cur)} tone="negative" />
        <StatCard title="Alertas de presupuesto" value={data.alertas.length} hint={data.alertas.length ? 'Revisa tus presupuestos' : 'Todo en orden'} />
      </div>

      <div className="grid two-cols">
        <div className="card">
          <div className="card-header">
            <h2>Metas de ahorro</h2>
            <Link to="/metas" className="small">Ver todas</Link>
          </div>
          {data.metas.length === 0 && <p className="muted">Aún no tienes metas. <Link to="/metas">Crea una</Link>.</p>}
          {data.metas.map((g) => (
            <div key={g.id} className="goal-row">
              <div className="row-between">
                <strong>{g.nombre}</strong>
                <span>{percent(g.avance)}</span>
              </div>
              <ProgressBar value={g.avance} label={g.nombre} />
              <small className="muted">{money(g.acumulado, cur)} de {money(g.montoObjetivo, cur)}
                {g.estado === 'COMPLETADA' ? ' · ¡Completada!' : ` · ${g.diasRestantes} días restantes`}</small>
            </div>
          ))}
        </div>

        <div className="card">
          <div className="card-header">
            <h2>Gastos por categoría</h2>
            <Link to="/estadisticas" className="small">Ver estadísticas</Link>
          </div>
          {data.gastosPorCategoria.length === 0 ? (
            <p className="muted">Sin gastos este mes.</p>
          ) : (
            <div className="pie-wrap">
              <ResponsiveContainer width="100%" height={220}>
                <PieChart>
                  <Pie data={data.gastosPorCategoria.map((c) => ({ ...c, total: Number(c.total) }))}
                       dataKey="total" nameKey="nombre" innerRadius={55} outerRadius={90} paddingAngle={2}>
                    {data.gastosPorCategoria.map((c) => <Cell key={c.categoryId} fill={c.color || '#6B7280'} />)}
                  </Pie>
                  <Tooltip formatter={(v) => money(v, cur)} />
                </PieChart>
              </ResponsiveContainer>
              <ul className="legend">
                {data.gastosPorCategoria.map((c) => (
                  <li key={c.categoryId}><span className="dot" style={{ background: c.color }} />{c.nombre} · {percent(c.porcentaje)}</li>
                ))}
              </ul>
            </div>
          )}
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h2>Últimos movimientos</h2>
          <Link to="/movimientos" className="small">Ver todos</Link>
        </div>
        {data.recientes.length === 0 ? <p className="muted">Aún no registras movimientos.</p> : (
          <ul className="tx-list">
            {data.recientes.map((t) => (
              <li key={t.id}>
                <span className="dot" style={{ background: t.categoryColor }} />
                <div className="grow">
                  <strong>{t.descripcion || t.categoryNombre}</strong>
                  <small className="muted">{t.categoryNombre} · {dateLabel(t.fecha)}</small>
                </div>
                <span className={t.tipo === 'INGRESO' ? 'amount positive' : 'amount negative'}>
                  {t.tipo === 'INGRESO' ? '+' : '−'}{money(t.monto, cur)}
                </span>
              </li>
            ))}
          </ul>
        )}
      </div>
    </section>
  );
}
