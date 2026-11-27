import { useCallback, useEffect, useState } from 'react';
import { errorMessage } from '../api/client.js';
import { categoryApi } from '../api/services.js';
import CategoryForm from '../components/CategoryForm.jsx';
import Loader from '../components/Loader.jsx';
import { useToast } from '../context/ToastContext.jsx';

/** RF-05: categorías base (solo lectura) y personales del usuario. */
export default function Categories() {
  const toast = useToast();
  const [items, setItems] = useState(null);
  const [editing, setEditing] = useState(null);

  const load = useCallback(() => categoryApi.list().then(setItems).catch(() => setItems([])), []);
  useEffect(() => { load(); }, [load]);

  const save = async (form) => {
    if (editing.id) await categoryApi.update(editing.id, form); else await categoryApi.create(form);
    toast(editing.id ? 'Categoría actualizada' : 'Categoría creada');
    setEditing(null);
    load();
  };

  const remove = async (c) => {
    if (!window.confirm(`¿Eliminar la categoría "${c.nombre}"?`)) return;
    try { await categoryApi.remove(c.id); toast('Categoría eliminada'); load(); }
    catch (e) { toast(errorMessage(e), 'error'); }
  };

  if (!items) return <Loader />;

  const group = (tipo) => items.filter((c) => c.tipo === tipo);

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Categorías</h1>
          <p className="muted">Las categorías base las define el administrador. Puedes crear tus propias categorías personales.</p>
        </div>
        <button className="btn btn-primary" onClick={() => setEditing({})}>+ Nueva categoría</button>
      </div>
      <div className="grid two-cols">
        {['GASTO', 'INGRESO'].map((tipo) => (
          <div key={tipo} className="card">
            <h2>{tipo === 'GASTO' ? 'Gastos' : 'Ingresos'}</h2>
            <ul className="tx-list">
              {group(tipo).map((c) => (
                <li key={c.id}>
                  <span className="dot" style={{ background: c.color }} />
                  <div className="grow"><strong>{c.nombre}</strong></div>
                  {c.esDefault ? <span className="badge badge-gray">Base</span> : (
                    <>
                      <button className="btn btn-small" onClick={() => setEditing(c)}>Editar</button>
                      <button className="btn btn-small btn-danger" onClick={() => remove(c)}>Eliminar</button>
                    </>
                  )}
                </li>
              ))}
            </ul>
          </div>
        ))}
      </div>
      {editing && <CategoryForm category={editing} onSubmit={save} onClose={() => setEditing(null)} />}
    </section>
  );
}
