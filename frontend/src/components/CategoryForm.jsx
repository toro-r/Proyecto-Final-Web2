import { useState } from 'react';
import { errorMessage, fieldErrors } from '../api/client.js';
import Field from './Field.jsx';
import Modal from './Modal.jsx';

/** Formulario de categoría reutilizado por el usuario (personales) y el administrador (base). */
export default function CategoryForm({ category, onSubmit, onClose }) {
  const isNew = !category.id;
  const [form, setForm] = useState({
    nombre: category.nombre || '',
    tipo: category.tipo || 'GASTO',
    color: category.color || '#0F766E',
  });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    if (!form.nombre.trim()) { setErrors({ nombre: 'El nombre es obligatorio' }); return; }
    try { await onSubmit(form); }
    catch (err) { setErrors(fieldErrors(err)); setError(errorMessage(err)); }
  };

  return (
    <Modal title={isNew ? 'Nueva categoría' : 'Editar categoría'} onClose={onClose}>
      <form onSubmit={submit} noValidate>
        {error && <div className="alert alert-danger">{error}</div>}
        <Field label="Nombre" error={errors.nombre}>
          <input maxLength={60} value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} />
        </Field>
        <Field label="Tipo" error={errors.tipo}>
          <select value={form.tipo} onChange={(e) => setForm({ ...form, tipo: e.target.value })}>
            <option value="GASTO">Gasto</option>
            <option value="INGRESO">Ingreso</option>
          </select>
        </Field>
        <Field label="Color" error={errors.color}>
          <input type="color" value={form.color} onChange={(e) => setForm({ ...form, color: e.target.value })} />
        </Field>
        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancelar</button>
          <button className="btn btn-primary">Guardar</button>
        </div>
      </form>
    </Modal>
  );
}
