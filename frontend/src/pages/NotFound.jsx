import { Link } from 'react-router-dom';

export default function NotFound() {
  return (
    <div className="auth-page">
      <div className="auth-card center">
        <h1 className="brand brand-lg">Finan<span>Z</span></h1>
        <h2>Página no encontrada</h2>
        <p className="muted">La ruta que buscas no existe.</p>
        <Link to="/" className="btn btn-primary">Ir al inicio</Link>
      </div>
    </div>
  );
}
