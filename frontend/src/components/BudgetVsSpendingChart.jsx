import {
  Bar, BarChart, CartesianGrid, Cell, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { money, percent } from '../utils/format.js';

// Mismos colores que las barras de progreso: OK, ADVERTENCIA (umbral) y EXCEDIDO (>= 100 %)
const LEVEL_COLORS = { OK: '#0F766E', ADVERTENCIA: '#D97706', EXCEDIDO: '#DC2626' };
const LIMIT_COLOR = '#B8C4C1';

const compact = (v) => new Intl.NumberFormat('es-CO', { notation: 'compact', maximumFractionDigits: 1 }).format(v);

function ChartTooltip({ active, payload, currency }) {
  if (!active || !payload?.length) return null;
  const d = payload[0].payload;
  return (
    <div className="chart-tooltip">
      <strong>{d.nombre}</strong>
      <div>Gastado: {money(d.gastado, currency)}</div>
      <div>Presupuesto: {money(d.limite, currency)}</div>
      <div>
        {percent(d.porcentaje)} usado ·{' '}
        {d.disponible >= 0 ? `quedan ${money(d.disponible, currency)}` : `excedido en ${money(-d.disponible, currency)}`}
      </div>
    </div>
  );
}

/**
 * RF-06 / RF-09 en Estadísticas: compara, por categoría, el gasto del periodo filtrado con su presupuesto.
 * Recibe presupuestoPorCategoria de GET /api/stats/summary (nombre, limite, gastado, disponible, porcentaje,
 * estadoAlerta). El presupuesto global no va aquí: se ve en la gráfica mensual de presupuesto, ingresos y gastos.
 */
export default function BudgetVsSpendingChart({ items, currency }) {
  const data = (items || []).map((b) => ({
    nombre: b.nombre,
    gastado: Number(b.gastado),
    limite: Number(b.limite),
    disponible: Number(b.disponible),
    porcentaje: b.porcentaje,
    nivel: b.estadoAlerta,
  }));

  if (data.length === 0) {
    return <p className="muted">No hay presupuestos por categoría en este periodo. Créalos en Presupuestos.</p>;
  }

  return (
    <ResponsiveContainer width="100%" height={320}>
      {/* Categorías en el eje X; por cada una, dos barras verticales: gasto y presupuesto */}
      <BarChart data={data} margin={{ top: 10, right: 10, left: 0, bottom: 0 }} barGap={4} barCategoryGap="25%">
        <CartesianGrid strokeDasharray="3 3" vertical={false} />
        <XAxis dataKey="nombre" tick={{ fontSize: 12 }} interval={0} />
        <YAxis tickFormatter={compact} width={55} />
        <Tooltip content={<ChartTooltip currency={currency} />} cursor={{ fillOpacity: 0.08 }} />
        <Legend
          payload={[
            { value: 'Gasto (normal)', type: 'square', color: LEVEL_COLORS.OK },
            { value: 'Gasto en alerta', type: 'square', color: LEVEL_COLORS.ADVERTENCIA },
            { value: 'Gasto excedido', type: 'square', color: LEVEL_COLORS.EXCEDIDO },
            { value: 'Presupuesto', type: 'square', color: LIMIT_COLOR },
          ]}
        />
        <Bar dataKey="gastado" name="Gasto" radius={[4, 4, 0, 0]} maxBarSize={36}>
          {data.map((d) => <Cell key={d.nombre} fill={LEVEL_COLORS[d.nivel] || LEVEL_COLORS.OK} />)}
        </Bar>
        <Bar dataKey="limite" name="Presupuesto" fill={LIMIT_COLOR} radius={[4, 4, 0, 0]} maxBarSize={36} />
      </BarChart>
    </ResponsiveContainer>
  );
}
