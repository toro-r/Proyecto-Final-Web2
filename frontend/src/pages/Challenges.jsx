import { useCallback, useEffect, useState } from 'react';
import { errorMessage } from '../api/client.js';
import { challengeApi } from '../api/services.js';
import Loader from '../components/Loader.jsx';
import ProgressBar from '../components/ProgressBar.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { dateLabel, money, percent } from '../utils/format.js';

const STATE = { EN_CURSO: 'En curso', CUMPLIDO: 'Cumplido', FALLIDO: 'No cumplido' };

/** RF-10 (opcional): retos de ahorro con progreso calculado a partir de los movimientos. */
export default function Challenges() {
  const { user } = useAuth();
  const toast = useToast();
  const [available, setAvailable] = useState(null);
  const [mine, setMine] = useState([]);
  const cur = user.moneda;

  const load = useCallback(() => {
    Promise.all([challengeApi.available(), challengeApi.mine()])
      .then(([a, m]) => { setAvailable(a); setMine(m); })
      .catch(() => setAvailable([]));
  }, []);
  useEffect(() => { load(); }, [load]);

  const join = async (c) => {
    try { await challengeApi.join(c.id); toast(`Te uniste al reto "${c.nombre}"`); load(); }
    catch (e) { toast(errorMessage(e), 'error'); }
  };

  const leave = async (p) => {
    if (!window.confirm(`¿Abandonar el reto "${p.reto.nombre}"?`)) return;
    try { await challengeApi.leave(p.id); toast('Saliste del reto'); load(); }
    catch (e) { toast(errorMessage(e), 'error'); }
  };

  if (!available) return <Loader />;

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Retos de ahorro</h1>
          <p className="muted">Participa en retos y FinanZ medirá tu progreso con tus movimientos.</p>
        </div>
      </div>

      <h2>Mis retos</h2>
      {mine.length === 0 ? <div className="card empty">Aún no participas en ningún reto.</div> : (
        <div className="grid cards-grid">
          {mine.map((p) => (
            <article key={p.id} className="card">
              <div className="row-between">
                <h3>{p.reto.nombre}</h3>
                <span className={`badge ${p.estado === 'CUMPLIDO' ? 'badge-green' : p.estado === 'FALLIDO' ? 'badge-red' : ''}`}>{STATE[p.estado]}</span>
              </div>
              <p className="small muted">{dateLabel(p.fechaInicio)} – {dateLabel(p.fechaFin)}</p>
              <ProgressBar value={p.porcentaje}
                           level={p.reto.tipo === 'LIMITAR_GASTO_CATEGORIA' && Number(p.porcentaje) >= 100 ? 'EXCEDIDO'
                             : p.reto.tipo === 'LIMITAR_GASTO_CATEGORIA' && Number(p.porcentaje) >= 80 ? 'ADVERTENCIA' : 'OK'}
                           label={p.reto.nombre} />
              <p className="small">
                {p.reto.tipo === 'AHORRAR_MONTO' ? 'Ahorrado' : 'Gastado'}: <strong>{money(p.valorActual, cur)}</strong> de {money(p.objetivo, cur)} ({percent(p.porcentaje)})
              </p>
              <p className="small muted">{p.mensaje}</p>
              {p.estado === 'EN_CURSO' && <button className="btn btn-small btn-danger" onClick={() => leave(p)}>Abandonar</button>}
            </article>
          ))}
        </div>
      )}

      <h2>Retos disponibles</h2>
      <div className="grid cards-grid">
        {available.map((c) => (
          <article key={c.id} className="card">
            <h3>{c.nombre}</h3>
            <p className="muted">{c.descripcion}</p>
            <p className="small">
              {c.tipo === 'AHORRAR_MONTO' ? 'Ahorrar' : `Gastar máximo en ${c.categoryNombre}`}: <strong>{money(c.montoObjetivo, cur)}</strong> · {c.duracionDias} días
            </p>
            {c.participando
              ? <span className="badge badge-green">Participando</span>
              : <button className="btn btn-small btn-primary" onClick={() => join(c)}>Unirme</button>}
          </article>
        ))}
      </div>
    </section>
  );
}
