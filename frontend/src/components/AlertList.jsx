/** RF-09: avisos de presupuesto. */
export default function AlertList({ alerts }) {
  if (!alerts?.length) return null;
  return (
    <div className="alerts">
      {alerts.map((a) => (
        <div key={a.budgetId} className={`alert ${a.nivel === 'EXCEDIDO' ? 'alert-danger' : 'alert-warning'}`}>
          <strong>{a.nivel === 'EXCEDIDO' ? '⛔' : '⚠️'}</strong> {a.mensaje}
        </div>
      ))}
    </div>
  );
}
