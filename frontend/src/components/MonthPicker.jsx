import { MONTHS } from '../utils/format.js';

/** Selector de periodo mes/año con flechas. */
export default function MonthPicker({ mes, anio, onChange }) {
  const move = (delta) => {
    let m = mes + delta;
    let a = anio;
    if (m < 1) { m = 12; a -= 1; }
    if (m > 12) { m = 1; a += 1; }
    onChange(m, a);
  };
  return (
    <div className="month-picker">
      <button className="btn-icon" onClick={() => move(-1)} aria-label="Mes anterior">‹</button>
      <span>{MONTHS[mes - 1]} {anio}</span>
      <button className="btn-icon" onClick={() => move(1)} aria-label="Mes siguiente">›</button>
    </div>
  );
}
