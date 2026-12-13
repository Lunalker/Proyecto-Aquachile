import { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api, { listarPostulacionesCandidato } from '../services/api';
import Icono from '../components/Icono';

export default function NuevaSolicitud() {
  const { idCandidato } = useParams();
  const navigate = useNavigate();
  const [solicitud, setSolicitud] = useState({
    cargo: '',
    familiaCargo: '',
    profesionalResponsable: '',
    evaluadorAsignado: '',
    fechaLimite: '',
    observaciones: '',
  });
  const [evaluadores, setEvaluadores] = useState([]);
  const [postulacionId, setPostulacionId] = useState(null);
  const [error, setError] = useState('');
  const [guardando, setGuardando] = useState(false);
  const [cargandoEvaluadores, setCargandoEvaluadores] = useState(true);

  useEffect(() => {
    let activo = true;
    async function cargarContextoCandidato() {
      const [candRes, postsRes, evaluadoresRes] = await Promise.all([
        api.get(`/candidatos/${idCandidato}`).catch(() => ({ data: null })),
        listarPostulacionesCandidato(idCandidato).catch(() => []),
        api.get('/usuarios/evaluadores').catch(() => ({ data: [] })),
      ]);
      if (!activo) return;

      const posts = Array.isArray(postsRes) ? postsRes : [];
      const ultimaPost = posts.sort((a, b) => (b.id ?? 0) - (a.id ?? 0))[0] || null;
      const disponibles = Array.isArray(evaluadoresRes.data) ? evaluadoresRes.data : [];
      setEvaluadores(disponibles);
      setCargandoEvaluadores(false);

      if (ultimaPost?.id) setPostulacionId(ultimaPost.id);

      const cand = candRes.data;
      setSolicitud((prev) => ({
        ...prev,
        cargo: prev.cargo || ultimaPost?.ofertaCargo || cand?.cargoPostula || '',
        familiaCargo: prev.familiaCargo || ultimaPost?.ofertaCategoria || cand?.familiaCargo || '',
        evaluadorAsignado: prev.evaluadorAsignado || disponibles[0]?.username || '',
      }));
    }
    cargarContextoCandidato();
    return () => { activo = false; };
  }, [idCandidato]);

  const handleChange = (e) => setSolicitud((prev) => ({ ...prev, [e.target.name]: e.target.value }));

  async function handleSubmit(event) {
    event.preventDefault();
    if (guardando) return;
    if (!solicitud.evaluadorAsignado) {
      setError('Selecciona un evaluador activo para asignar la solicitud.');
      return;
    }
    setGuardando(true);
    setError('');
    try {
      await api.post('/solicitudes', {
        ...solicitud,
        fechaLimite: solicitud.fechaLimite || null,
        candidato: { id: Number(idCandidato) },
        ...(postulacionId ? { postulacionId: Number(postulacionId) } : {}),
      });
      navigate('/solicitudes', { replace: true });
    } catch (err) {
      setError(
        err.response?.status === 403
          ? 'No tienes permisos para crear solicitudes.'
          : 'No se pudo crear la solicitud. Revisa los datos y la conexión.'
      );
    } finally {
      setGuardando(false);
    }
  }

  return (
    <div className="page-container form-shell">
      <div className="page-heading">
        <div>
          <p className="eyebrow">EVALUACIONES PSICOLABORALES</p>
          <h1 className="page-title">Nueva solicitud</h1>
          <p className="page-description">
            Solicitud asociada al candidato #{idCandidato}
            {postulacionId ? ` · Postulación #${postulacionId}` : ''}.
          </p>
        </div>
        <button type="button" onClick={() => navigate('/')} className="btn btn-secondary">
          <Icono nombre="flecha" size={15} className="rotate-180" />
          Volver al panel
        </button>
      </div>
      {error && <div role="alert" className="alert-box alert-box-error">{error}</div>}
      <form onSubmit={handleSubmit} className="panel form-panel">
        <div className="form-panel-head">
          <h2>Datos de la solicitud</h2>
          <p>Define el cargo, la persona responsable, el evaluador y el plazo cuando corresponda.</p>
        </div>
        <div className="form-panel-body">
          <div className="form-grid">
            {[
              { name: 'cargo', label: 'Cargo a evaluar' },
              { name: 'familiaCargo', label: 'Familia de cargo' },
              { name: 'profesionalResponsable', label: 'Profesional responsable del proceso' },
            ].map((campo) => (
              <div className="field" key={campo.name}>
                <label htmlFor={campo.name}>{campo.label} *</label>
                <input
                  id={campo.name}
                  name={campo.name}
                  required
                  disabled={guardando}
                  value={solicitud[campo.name]}
                  onChange={handleChange}
                />
              </div>
            ))}
            <div className="field">
              <label htmlFor="evaluadorAsignado">Evaluador asignado *</label>
              <select
                id="evaluadorAsignado"
                name="evaluadorAsignado"
                required
                disabled={guardando || cargandoEvaluadores || evaluadores.length === 0}
                value={solicitud.evaluadorAsignado}
                onChange={handleChange}
              >
                <option value="">{cargandoEvaluadores ? 'Cargando evaluadores...' : 'Selecciona un evaluador'}</option>
                {evaluadores.map((evaluador) => (
                  <option key={evaluador.id} value={evaluador.username}>
                    {evaluador.nombreCompleto} · {evaluador.username}
                  </option>
                ))}
              </select>
              {!cargandoEvaluadores && evaluadores.length === 0 && (
                <small className="field-hint">No hay evaluadores activos disponibles. Habilita una cuenta EVALUADOR antes de crear la solicitud.</small>
              )}
            </div>
            <div className="field">
              <label htmlFor="fechaLimite">Fecha límite (opcional)</label>
              <input
                id="fechaLimite"
                name="fechaLimite"
                type="date"
                value={solicitud.fechaLimite}
                disabled={guardando}
                onChange={handleChange}
              />
              <small className="field-hint">No se asigna una fecha automáticamente. Puedes definirla ahora o desde Gestión de plazos.</small>
            </div>
            <div className="field form-wide">
              <label htmlFor="observaciones">Observaciones iniciales</label>
              <textarea
                id="observaciones"
                name="observaciones"
                value={solicitud.observaciones}
                onChange={handleChange}
                disabled={guardando}
                rows={4}
                placeholder="Agrega información general del proceso (solo datos ficticios)."
              />
            </div>
          </div>
        </div>
        <div className="form-actions">
          <button type="button" className="btn btn-secondary" onClick={() => navigate('/')}>Cancelar</button>
          <button type="submit" className="btn btn-primary" disabled={guardando || cargandoEvaluadores || evaluadores.length === 0}>
            <Icono nombre="check" size={16} />
            {guardando ? 'Guardando...' : 'Guardar solicitud'}
          </button>
        </div>
      </form>
    </div>
  );
}
