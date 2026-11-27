/** Barra de progreso. El ancho se limita a 100% aunque el valor sea mayor. */
export default function ProgressBar({ value = 0, level = 'OK', label }) {
  const n = Math.max(0, Math.min(100, Number(value)));
  const cls = level === 'EXCEDIDO' ? 'danger' : level === 'ADVERTENCIA' ? 'warning' : 'ok';
  return (
    <div className="progress" role="progressbar" aria-valuenow={n} aria-valuemin={0} aria-valuemax={100} aria-label={label}>
      <div className={`progress-fill ${cls}`} style={{ width: `${n}%` }} />
    </div>
  );
}
