const LOCALES = { COP: 'es-CO', USD: 'en-US', EUR: 'es-ES', MXN: 'es-MX' };

/** Formatea dinero. Los montos llegan como números decimales exactos desde la API. */
export function money(value, currency = 'COP') {
  const n = Number(value ?? 0);
  const decimals = currency === 'COP' ? (Number.isInteger(n) ? 0 : 2) : 2;
  return new Intl.NumberFormat(LOCALES[currency] || 'es-CO', {
    style: 'currency',
    currency,
    minimumFractionDigits: decimals,
    maximumFractionDigits: 2,
  }).format(n);
}

export function percent(value) {
  const n = Number(value ?? 0);
  return `${Number.isInteger(n) ? n : n.toFixed(1)}%`;
}

export function dateLabel(iso) {
  if (!iso) return '';
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d).toLocaleDateString('es-CO', { day: '2-digit', month: 'short', year: 'numeric' });
}

/** Fecha local en formato AAAA-MM-DD (sin desfase por zona horaria). */
export function todayIso() {
  const d = new Date();
  return toIso(d);
}

export function toIso(d) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

export function monthRange(year, month) {
  const first = new Date(year, month - 1, 1);
  const last = new Date(year, month, 0);
  return { desde: toIso(first), hasta: toIso(last) };
}

export const MONTHS = [
  'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
  'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
];

export const CURRENCIES = ['COP', 'USD', 'EUR', 'MXN'];
