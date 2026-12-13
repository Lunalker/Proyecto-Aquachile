import { useCallback, useEffect, useState } from 'react';
import api from '../services/api';
import EstadoBadge from '../components/EstadoBadge';
import './GestionPlazos.css';

export default function GestionPlazos() {
  const [solicitudes, setSolicitudes] = useState([]);
  const [fechas, setFechas] = useState({});
  const [asignaciones, setAsignaciones] = useState({});
  const [evaluadores, setEvaluadores] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [guardando, setGuardando] = useState(null);
  const [guardandoAsignacion, setGuardandoAsignacion] = useState(null);
  const [error, setError] = useState('');
  const [mensaje, setMensaje] = useState('');

  const cargar = useCallback(async () => {
    setCargando(true);
    setError('');
    try {
      const [respuesta, respuestaEvaluadores] = await Promise.all([
        api.get('/solicitudes'),
        api.get('/usuarios/evaluadores').catch(() => ({ data: [] })),
      ]);
      const registros = Array.isArray(respuesta.data) ? respuesta.data : [];
      setSolicitudes(registros);
      setEvaluadores(Array.isArray(respuestaEvaluadores.data) ? respuestaEvaluadores.data : []);
      setAsignaciones(Object.fromEntries(registros.map((s) => [s.id, {
        evaluadorAsignado: s.evaluadorAsignado || '',
        profesionalResponsable: s.profesionalResponsable || '',
      }])));
    } catch {
      setError('No se pudieron cargar las solicitudes.');
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => { cargar(); }, [cargar]);

  async function guardarAsignacionDeSolicitud(id) {
    const cambios = asignaciones[id] || {};
    setGuardandoAsignacion(id);
    setError('');
    setMensaje('');
    try {
      const respuesta = await api.put(`/solicitudes/${id}/asignacion`, {
        evaluadorAsignado: cambios.evaluadorAsignado || null,
        profesionalResponsable: cambios.profesionalResponsable || null,
      });
      setSolicitudes((actuales) => actuales.map((s) => s.id === id ? {
        ...s,
        evaluadorAsignado: respuesta.data.evaluadorAsignado,
        profesionalResponsable: respuesta.data.profesionalResponsable,
      } : s));
      setMensaje(`Asignación de la solicitud #${id} actualizada.`);
    } catch (err) {
      setError(err.response?.data?.error || 'No fue posible actualizar la asignación.');
    } finally {
      setGuardandoAsignacion(null);
    }
  }

  async function guardar(id) {
    const fechaLimite = fechas[id] ?? solicitudes.find((s) => s.id === id)?.fechaLimite ?? '';
    setGuardando(id);
    setError('');
    setMensaje('');
    try {
      const respuesta = await api.put(`/solicitudes/${id}/plazo`, { fechaLimite: fechaLimite || null });
      setSolicitudes((actuales) => actuales.map((s) => s.id === id ? { ...s, fechaLimite: respuesta.data.fechaLimite } : s));
      setFechas((actuales) => ({ ...actuales, [id]: respuesta.data.fechaLimite || '' }));
      setMensaje(`Plazo de la solicitud #${id} actualizado.`);
    } catch (err) {
      setError(err.response?.data?.error || 'No fue posible guardar el plazo.');
    } finally {
      setGuardando(null);
    }
  }

  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <p className="eyebrow">ADMINISTRACIÓN DE SOLICITUDES</p>
          <h1 className="page-title">Gestión de plazos</h1>
          <p className="page-description">Asigna evaluadores y responsables, y define o actualiza fechas límite. Los plazos vacíos se mantienen como “Sin plazo definido”.</p>
        </div>
        <button type="button" className="btn btn-secondary" onClick={cargar} disabled={cargando}>Actualizar</button>
      </div>
      {error && <div className="alert-box alert-box-error" role="alert">{error}</div>}
      {mensaje && <div className="alert-box alert-box-success" role="status">{mensaje}</div>}
      <section className="panel">
        <div className="panel-heading">
          <div><h2>Plazos por solicitud</h2><p>Solo el perfil Analista puede mantener asignaciones y plazos. Las solicitudes históricas sin evaluador también pueden completarse aquí.</p></div>
        </div>
        {cargando ? <p className="empty-state" role="status">Cargando solicitudes...</p> : solicitudes.length === 0 ? <p className="empty-state">No existen solicitudes registradas.</p> : (
          <div className="table-scroll">
            <table className="data-table">
              <thead><tr><th>Código</th><th>Candidato</th><th>Responsable</th><th>Evaluador</th><th>Estado</th><th>Fecha límite</th><th>Acciones</th></tr></thead>
              <tbody>{solicitudes.map((solicitud) => (
                <tr key={solicitud.id}>
                  <td className="table-id">SOL-{String(solicitud.id).padStart(6, '0')}</td>
                  <td>{solicitud.candidato?.nombre || 'Sin candidato'}</td>
                  <td>
                    <input
                      aria-label={`Responsable solicitud ${solicitud.id}`}
                      value={asignaciones[solicitud.id]?.profesionalResponsable ?? ''}
                      onChange={(e) => setAsignaciones((actuales) => ({
                        ...actuales,
                        [solicitud.id]: { ...actuales[solicitud.id], profesionalResponsable: e.target.value },
                      }))}
                    />
                  </td>
                  <td>
                    <select
                      aria-label={`Evaluador solicitud ${solicitud.id}`}
                      value={asignaciones[solicitud.id]?.evaluadorAsignado ?? ''}
                      onChange={(e) => setAsignaciones((actuales) => ({
                        ...actuales,
                        [solicitud.id]: { ...actuales[solicitud.id], evaluadorAsignado: e.target.value },
                      }))}
                    >
                      <option value="">Sin asignar</option>
                      {evaluadores.map((evaluador) => <option key={evaluador.id} value={evaluador.username}>{evaluador.nombreCompleto}</option>)}
                    </select>
                  </td>
                  <td><EstadoBadge estado={solicitud.estado} /></td>
                  <td><input aria-label={`Fecha límite solicitud ${solicitud.id}`} type="date" value={fechas[solicitud.id] ?? solicitud.fechaLimite ?? ''} onChange={(e) => setFechas((actuales) => ({ ...actuales, [solicitud.id]: e.target.value }))} /></td>
                  <td>
                    <div className="table-actions">
                      <button type="button" className="btn btn-secondary btn-small" onClick={() => guardarAsignacionDeSolicitud(solicitud.id)} disabled={guardandoAsignacion === solicitud.id}>
                        {guardandoAsignacion === solicitud.id ? 'Guardando...' : 'Guardar asignación'}
                      </button>
                      <button type="button" className="btn btn-primary btn-small" onClick={() => guardar(solicitud.id)} disabled={guardando === solicitud.id}>
                        {guardando === solicitud.id ? 'Guardando...' : 'Guardar plazo'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}</tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
