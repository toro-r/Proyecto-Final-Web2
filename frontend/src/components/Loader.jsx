export default function Loader({ full = false, text = 'Cargando…' }) {
  return (
    <div className={full ? 'loader loader-full' : 'loader'} role="status">
      <span className="spinner" aria-hidden="true" />
      <span>{text}</span>
    </div>
  );
}
