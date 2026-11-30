import { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { validarCandidato } from '../utils/validarCandidato';
import {
  CATALOGO_CARGOS,
  FAMILIAS_CARGO_BASE,
  UBICACIONES_BASE,
  UNIDADES_BASE,
  VALOR_OTRO,
  buscarInfoCargo,
  combinarOpcionesUnicas,
} from '../constants/catalogosCargos';
import {
  BLOQUES_HORARIOS_40_MIN,
  construirUrlGoogleCalendar,
} from '../utils/generarEnlaceGoogleCalendar';
import EstadoBadge from '../components/EstadoBadge';
import Icono from '../components/Icono';

const API_CANDIDATOS = '/candidatos';

const formatearHora = (hora) => (hora ? String(hora).slice(0, 5) : '');

function obtenerEtiquetaBloque(hora) {
  const h = formatearHora(hora);
  if (!h) return 'Sin agendar';
  const bloque = BLOQUES_HORARIOS_40_MIN.find((b) => b.valor === h);
  return bloque ? bloque.etiqueta : `${h} hrs`;
}

function construirUrlVistaDiaGoogleCalendar(fechaISO) {
  if (!fechaISO) return 'https://calendar.google.com/calendar/r';
  const [anio, mes, dia] = String(fechaISO).slice(0, 10).split('-');
  if (!anio || !mes || !dia) return 'https://calendar.google.com/calendar/r';
  return `https://calendar.google.com/calendar/r/day/${anio}/${mes}/${dia}`;
}

const desdeCandidato = (c) => ({
  nombre: c.nombre ?? '',
  correo: c.correo ?? '',
  telefono: c.telefono ?? '',
  cargoPostula: c.cargoPostula ?? '',
  familiaCargo: c.familiaCargo ?? '',
  origen: c.origen ?? 'Externo',
  ubicacion: c.ubicacion ?? '',
  unidad: c.unidad ?? '',
  fechaCita: c.fechaCita ?? '',
  horaCita: formatearHora(c.horaCita),
});

const camposDetalle = [
  { nombre: 'nombre', etiqueta: 'Nombre completo' },
  { nombre: 'correo', etiqueta: 'Correo electrónico' },
  { nombre: 'telefono', etiqueta: 'Teléfono' },
  { nombre: 'cargoPostula', etiqueta: 'Cargo al que postula' },
  { nombre: 'familiaCargo', etiqueta: 'Familia de cargo' },
  { nombre: 'ubicacion', etiqueta: 'Ubicación' },
  { nombre: 'unidad', etiqueta: 'Unidad' },
];

const camposTextoEdicion = [
  { nombre: 'nombre', etiqueta: 'Nombre completo', requerido: true },
  { nombre: 'correo', etiqueta: 'Correo electrónico', tipo: 'email', requerido: true },
  { nombre: 'telefono', etiqueta: 'Teléfono', tipo: 'tel' },
];

export default function CandidatoDetalle() {
  const { idCandidato } = useParams();
  const { usuario } = useAuth();
  const esAnalista = usuario?.rol === 'ANALISTA';

  const [candidato, setCandidato] = useState(null);
  const [formulario, setFormulario] = useState(null);
  const [candidatosExistentes, setCandidatosExistentes] = useState([]);
  const [tieneSolicitud, setTieneSolicitud] = useState(false);
  const [yaEvaluado, setYaEvaluado] = useState(false);
  const [solicitudAsociada, setSolicitudAsociada] = useState(null);
  const [evaluacionAsociada, setEvaluacionAsociada] = useState(null);
  const [modoManual, setModoManual] = useState({
    cargoPostula: false,
    familiaCargo: false,
    ubicacion: false,
    unidad: false,
  });
  const [cargando, setCargando] = useState(true);
  const [editando, setEditando] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState('');
  const [mensaje, setMensaje] = useState('');
  const [errores, setErrores] = useState({});

  const opcionesCargos = useMemo(
    () =>
      combinarOpcionesUnicas(
        CATALOGO_CARGOS.map((c) => c.cargo),
        candidatosExistentes.map((c) => c.cargoPostula)
      ),
    [candidatosExistentes]
  );

  const opcionesFamilias = useMemo(
    () =>
      combinarOpcionesUnicas(
        FAMILIAS_CARGO_BASE,
        candidatosExistentes.map((c) => c.familiaCargo)
      ),
    [candidatosExistentes]
  );

  const opcionesUbicaciones = useMemo(
    () =>
      combinarOpcionesUnicas(
        UBICACIONES_BASE,
        candidatosExistentes.map((c) => c.ubicacion)
      ),
    [candidatosExistentes]
  );

  const opcionesUnidades = useMemo(
    () =>
      combinarOpcionesUnicas(
        UNIDADES_BASE,
        candidatosExistentes.map((c) => c.unidad)
      ),
    [candidatosExistentes]
  );

  useEffect(() => {
    let activo = true;
    async function cargar() {
      setCargando(true);
      setError('');
      setMensaje('');
      setEditando(false);
      setErrores({});
      setCandidato(null);
      setFormulario(null);
      setTieneSolicitud(false);
      setYaEvaluado(false);
      setSolicitudAsociada(null);
      setEvaluacionAsociada(null);
      try {
        const [candidatoRes, todosRes, solicitudesRes, evaluacionesRes] = await Promise.allSettled([
          api.get(`${API_CANDIDATOS}/${idCandidato}`),
          esAnalista ? api.get(API_CANDIDATOS) : Promise.resolve({ data: [] }),
          api.get('/solicitudes'),
          api.get('/evaluaciones'),
        ]);
        if (!activo) return;

        const lista =
          todosRes.status === 'fulfilled' && Array.isArray(todosRes.value?.data)
            ? todosRes.value.data
            : [];
        const listaSolicitudes =
          solicitudesRes.status === 'fulfilled' && Array.isArray(solicitudesRes.value?.data)
            ? solicitudesRes.value.data
            : [];
        const listaEvaluaciones =
          evaluacionesRes.status === 'fulfilled' && Array.isArray(evaluacionesRes.value?.data)
            ? evaluacionesRes.value.data
            : [];

        const solicitudesCandidato = listaSolicitudes
          .filter((s) => String(s.candidato?.id) === String(idCandidato))
          .sort((a, b) => (b.id ?? 0) - (a.id ?? 0));

        const ultimaSolicitud = solicitudesCandidato[0] || null;
        const datosCandidato =
          candidatoRes.status === 'fulfilled' && candidatoRes.value?.data
            ? candidatoRes.value.data
            : ultimaSolicitud?.candidato || null;

        if (!datosCandidato) {
          const status = candidatoRes.status === 'rejected' ? candidatoRes.reason?.response?.status : 404;
          setError(
            status === 404
              ? 'No se encontró el candidato solicitado.'
              : 'No se pudo cargar el candidato. Revisa los permisos o la conexión con Spring Boot.'
          );
          return;
        }

        const evaluacionEncontrada = ultimaSolicitud
          ? listaEvaluaciones.find((ev) => String(ev.solicitud?.id) === String(ultimaSolicitud.id)) || null
          : null;

        const existe = solicitudesCandidato.length > 0;
        const evaluado = solicitudesCandidato.some(
          (s) =>
            String(s.estado ?? '').toLowerCase() === 'finalizada' ||
            listaEvaluaciones.some((ev) => String(ev.solicitud?.id) === String(s.id))
        );

        setCandidatosExistentes(lista);
        setTieneSolicitud(existe);
        setYaEvaluado(evaluado);
        setSolicitudAsociada(ultimaSolicitud);
        setEvaluacionAsociada(evaluacionEncontrada);
        setCandidato(datosCandidato);
        setFormulario(desdeCandidato(datosCandidato));
      } catch {
        if (!activo) return;
        setError('No se pudo cargar el candidato. Revisa que Spring Boot y MySQL estén funcionando.');
      } finally {
        if (activo) setCargando(false);
      }
    }
    cargar();
    return () => {
      activo = false;
    };
  }, [idCandidato, esAnalista]);

  function iniciarEdicion() {
    if (!esAnalista || yaEvaluado) return;
    setError('');
    setMensaje('');
    setErrores({});
    const f = desdeCandidato(candidato);
    setFormulario(f);
    setModoManual({
      cargoPostula:
        Boolean(f.cargoPostula) &&
        !opcionesCargos.some((o) => o.toLowerCase() === f.cargoPostula.toLowerCase()),
      familiaCargo:
        Boolean(f.familiaCargo) &&
        !opcionesFamilias.some((o) => o.toLowerCase() === f.familiaCargo.toLowerCase()),
      ubicacion:
        Boolean(f.ubicacion) &&
        !opcionesUbicaciones.some((o) => o.toLowerCase() === f.ubicacion.toLowerCase()),
      unidad:
        Boolean(f.unidad) &&
        !opcionesUnidades.some((o) => o.toLowerCase() === f.unidad.toLowerCase()),
    });
    setEditando(true);
  }

  function actualizarCampo(event) {
    const { name, value } = event.target;
    setFormulario((anterior) => ({ ...anterior, [name]: value }));
    setErrores((prev) => ({ ...prev, [name]: undefined }));
  }

  function handleSelectCatalogo(campo, valor) {
    if (valor === VALOR_OTRO) {
      setModoManual((prev) => ({ ...prev, [campo]: true }));
      setFormulario((prev) => ({ ...prev, [campo]: '' }));
      setErrores((prev) => ({ ...prev, [campo]: undefined }));
      return;
    }

    if (campo === 'cargoPostula') {
      const info = buscarInfoCargo(valor);
      setFormulario((prev) => ({
        ...prev,
        cargoPostula: valor,
        familiaCargo: info ? info.familiaCargo : prev.familiaCargo,
        ubicacion: info ? info.ubicacion : prev.ubicacion,
        unidad: info ? info.unidad : prev.unidad,
      }));
      if (info) {
        setModoManual((prev) => ({
          ...prev,
          familiaCargo: false,
          ubicacion: false,
          unidad: false,
        }));
      }
      setErrores((prev) => ({
        ...prev,
        cargoPostula: undefined,
        familiaCargo: undefined,
        ubicacion: undefined,
        unidad: undefined,
      }));
      return;
    }

    setFormulario((prev) => ({ ...prev, [campo]: valor }));
    setErrores((prev) => ({ ...prev, [campo]: undefined }));
  }

  function volverASelect(campo) {
    setModoManual((prev) => ({ ...prev, [campo]: false }));
    setFormulario((prev) => ({ ...prev, [campo]: '' }));
    setErrores((prev) => ({ ...prev, [campo]: undefined }));
  }

  function cancelarEdicion() {
    setFormulario(desdeCandidato(candidato));
    setError('');
    setErrores({});
    setEditando(false);
  }

  async function guardarCambios(event) {
    event.preventDefault();
    if (!esAnalista || guardando || !formulario || yaEvaluado) return;
    setError('');
    setMensaje('');
    const { datos, errores: erroresActuales, valido } = validarCandidato(formulario);
    setErrores(erroresActuales);
    if (!valido) {
      setError('Revisa los campos marcados antes de guardar.');
      return;
    }
    setGuardando(true);
    try {
      const respuesta = await api.put(`${API_CANDIDATOS}/${idCandidato}`, datos);
      setCandidato(respuesta.data);
      setFormulario(desdeCandidato(respuesta.data));
      setEditando(false);
      setErrores({});
      setMensaje('Los datos del candidato se actualizaron correctamente.');
    } catch (err) {
      if (err.response?.status === 404) setError('Este candidato ya no existe. Regresa al listado.');
      else if (err.response?.status === 400)
        setError('Revisa los campos obligatorios y el formato del correo.');
      else if (err.response?.status === 409 || err.response?.status === 500)
        setError('No se pudieron guardar los cambios. Verifica que el correo no pertenezca a otro candidato.');
      else setError('No se pudieron guardar los cambios. Revisa la conexión con Spring Boot.');
    } finally {
      setGuardando(false);
    }
  }

  function renderCampoCatalogoEdicion({ nombre, etiqueta, requerido, opciones, placeholderSelect }) {
    const esManual = modoManual[nombre];
    const idInput = `campo-${nombre}`;
    return (
      <div className="field" key={nombre}>
        <label htmlFor={idInput}>
          {etiqueta}
          {requerido ? ' *' : ''}
        </label>
        {!esManual ? (
          <select
            id={idInput}
            name={nombre}
            required={Boolean(requerido)}
            value={formulario[nombre]}
            onChange={(e) => handleSelectCatalogo(nombre, e.target.value)}
            aria-invalid={Boolean(errores[nombre])}
            aria-describedby={errores[nombre] ? `error-${nombre}` : undefined}
            disabled={guardando}
          >
            <option value="">{placeholderSelect}</option>
            {opciones.map((op) => (
              <option key={op} value={op}>
                {op}
              </option>
            ))}
            <option value={VALOR_OTRO}>+ Otro (escribir manualmente)...</option>
          </select>
        ) : (
          <div className="flex items-center gap-2">
            <input
              id={idInput}
              name={nombre}
              type="text"
              required={Boolean(requerido)}
              value={formulario[nombre]}
              onChange={actualizarCampo}
              aria-invalid={Boolean(errores[nombre])}
              aria-describedby={errores[nombre] ? `error-${nombre}` : undefined}
              disabled={guardando}
              className="flex-1"
            />
            <button
              type="button"
              className="btn btn-secondary btn-small"
              onClick={() => volverASelect(nombre)}
              disabled={guardando}
            >
              Ver lista
            </button>
          </div>
        )}
        {errores[nombre] && (
          <p id={`error-${nombre}`} className="field-error mt-1 text-sm text-red-700">
            {errores[nombre]}
          </p>
        )}
      </div>
    );
  }

  const tieneCita = Boolean(candidato?.fechaCita && candidato?.horaCita);
  const puedeAgendar = Boolean(candidato) && esAnalista && !tieneSolicitud && !yaEvaluado;
  const puedeVerCita = Boolean(candidato) && tieneCita && !yaEvaluado;
  const mostrarSeccionCalendar = puedeAgendar || puedeVerCita;

  const urlAgendarGoogleCalendar = puedeAgendar
    ? construirUrlGoogleCalendar({
        nombreCandidato: candidato.nombre,
        correoCandidato: candidato.correo,
        cargo: candidato.cargoPostula,
        ubicacion: candidato.ubicacion,
        fechaCita: candidato.fechaCita || '',
        horaCita: formatearHora(candidato.horaCita),
      })
    : null;

  const urlVerDiaGoogleCalendar = puedeVerCita
    ? construirUrlVistaDiaGoogleCalendar(candidato.fechaCita)
    : null;

  return (
    <div className="page-container form-shell">
      <div className="page-heading">
        <div>
          <p className="eyebrow">GESTIÓN DE CANDIDATOS</p>
          <h1 className="page-title">Ficha de candidato #{idCandidato}</h1>
          <p className="page-description">
            {!esAnalista || yaEvaluado
              ? 'Consulta los antecedentes registrados y el resultado de la evaluación psicolaboral.'
              : 'Consulta y actualiza los antecedentes registrados.'}
          </p>
        </div>
        <Link to={esAnalista ? '/' : '/solicitudes'} className="btn btn-secondary">
          <Icono nombre="flecha" size={15} className="rotate-180" />
          {esAnalista ? 'Volver al panel' : 'Volver a solicitudes'}
        </Link>
      </div>
      {mensaje && (
        <div role="status" className="alert-box alert-box-success">
          {mensaje}
        </div>
      )}
      {error && (
        <div role="alert" className="alert-box alert-box-error">
          {error}
        </div>
      )}
      {cargando ? (
        <div className="panel empty-state" role="status">
          Cargando candidato...
        </div>
      ) : !candidato ? (
        <div className="panel empty-state">No se pudo mostrar la información.</div>
      ) : (
        <>
          <section className="panel form-panel">
            <div className="form-panel-head">
              <h2>{editando ? 'Editar información' : 'Información del postulante'}</h2>
              <p>
                {editando
                  ? 'Modifica los datos necesarios y guarda los cambios.'
                  : 'Antecedentes principales asociados al registro.'}
              </p>
            </div>
            {!editando ? (
              <>
                <dl className="detail-grid">
                  {camposDetalle.map(({ nombre, etiqueta }) => (
                    <div key={nombre} className="detail-item">
                      <dt>{etiqueta}</dt>
                      <dd>{candidato[nombre] || 'No registrado'}</dd>
                    </div>
                  ))}
                  <div className="detail-item">
                    <dt>Origen</dt>
                    <dd>
                      <span
                        className={`status-badge ${
                          String(candidato.origen).toLowerCase() === 'interno' ? 'interno' : 'externo'
                        }`}
                      >
                        {candidato.origen || 'No registrado'}
                      </span>
                    </dd>
                  </div>
                  <div className="detail-item">
                    <dt>Fecha de entrevista agendada</dt>
                    <dd>{candidato.fechaCita || 'Sin agendar'}</dd>
                  </div>
                  <div className="detail-item">
                    <dt>Hora de entrevista agendada</dt>
                    <dd>{obtenerEtiquetaBloque(candidato.horaCita)}</dd>
                  </div>
                  {mostrarSeccionCalendar && (
                    <div className="detail-item">
                      <dt>Google Calendar</dt>
                      <dd style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
                        {urlAgendarGoogleCalendar && (
                          <a
                            href={urlAgendarGoogleCalendar}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="btn btn-primary btn-small"
                          >
                            Agendar cita en Google Calendar
                          </a>
                        )}
                        {urlVerDiaGoogleCalendar && (
                          <a
                            href={urlVerDiaGoogleCalendar}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="btn btn-secondary btn-small"
                          >
                            Ver cita en Google Calendar
                          </a>
                        )}
                      </dd>
                    </div>
                  )}
                </dl>

                <div className="form-actions">
                  {esAnalista && !yaEvaluado && (
                    <button type="button" className="btn btn-secondary" onClick={iniciarEdicion}>
                      <Icono nombre="editar" size={16} />
                      Editar candidato
                    </button>
                  )}
                  <Link
                    className="btn btn-secondary"
                    to={`/documentos/${candidato.id}`}
                    state={{ nombre: candidato.nombre }}
                  >
                    <Icono nombre="clipboard" size={16} />
                    Documentos / CV
                  </Link>
                  {esAnalista && !tieneSolicitud && (
                    <Link className="btn btn-primary" to={`/nueva-solicitud/${candidato.id}`}>
                      <Icono nombre="mas" size={16} />
                      Crear solicitud
                    </Link>
                  )}
                </div>
              </>
            ) : (
              <form onSubmit={guardarCambios} noValidate>
                <div className="form-panel-body">
                  <div className="form-grid">
                    {camposTextoEdicion.map(({ nombre, etiqueta, requerido, tipo }) => (
                      <div className="field" key={nombre}>
                        <label htmlFor={`campo-${nombre}`}>
                          {etiqueta}
                          {requerido ? ' *' : ''}
                        </label>
                        <input
                          id={`campo-${nombre}`}
                          name={nombre}
                          type={tipo || 'text'}
                          required={Boolean(requerido)}
                          value={formulario[nombre]}
                          onChange={actualizarCampo}
                          aria-invalid={Boolean(errores[nombre])}
                          aria-describedby={errores[nombre] ? `error-${nombre}` : undefined}
                          disabled={guardando}
                        />
                        {errores[nombre] && (
                          <p id={`error-${nombre}`} className="field-error mt-1 text-sm text-red-700">
                            {errores[nombre]}
                          </p>
                        )}
                      </div>
                    ))}

                    {renderCampoCatalogoEdicion({
                      nombre: 'cargoPostula',
                      etiqueta: 'Cargo al que postula',
                      requerido: true,
                      opciones: opcionesCargos,
                      placeholderSelect: 'Selecciona un cargo...',
                    })}

                    {renderCampoCatalogoEdicion({
                      nombre: 'familiaCargo',
                      etiqueta: 'Familia de cargo',
                      requerido: false,
                      opciones: opcionesFamilias,
                      placeholderSelect: 'Selecciona familia de cargo...',
                    })}

                    {renderCampoCatalogoEdicion({
                      nombre: 'ubicacion',
                      etiqueta: 'Ubicación',
                      requerido: false,
                      opciones: opcionesUbicaciones,
                      placeholderSelect: 'Selecciona ubicación...',
                    })}

                    {renderCampoCatalogoEdicion({
                      nombre: 'unidad',
                      etiqueta: 'Unidad',
                      requerido: false,
                      opciones: opcionesUnidades,
                      placeholderSelect: 'Selecciona unidad...',
                    })}

                    <div className="field">
                      <label htmlFor="campo-origen">Origen</label>
                      <select
                        id="campo-origen"
                        name="origen"
                        value={formulario.origen}
                        onChange={actualizarCampo}
                        disabled={guardando}
                      >
                        <option value="Externo">Externo</option>
                        <option value="Interno">Interno</option>
                      </select>
                    </div>

                    <div className="field">
                      <label htmlFor="campo-fechaCita">Fecha de entrevista</label>
                      <input
                        id="campo-fechaCita"
                        name="fechaCita"
                        type="date"
                        value={formulario.fechaCita}
                        onChange={actualizarCampo}
                        disabled={guardando}
                      />
                    </div>

                    <div className="field">
                      <label htmlFor="campo-horaCita">Bloque horario (40 min)</label>
                      <select
                        id="campo-horaCita"
                        name="horaCita"
                        value={formulario.horaCita}
                        onChange={actualizarCampo}
                        disabled={guardando}
                      >
                        <option value="">Sin hora asignada</option>
                        {formulario.horaCita &&
                          !BLOQUES_HORARIOS_40_MIN.some((b) => b.valor === formulario.horaCita) && (
                            <option value={formulario.horaCita}>{formulario.horaCita} hrs</option>
                          )}
                        {BLOQUES_HORARIOS_40_MIN.map((bloque) => (
                          <option key={bloque.valor} value={bloque.valor}>
                            {bloque.etiqueta}
                          </option>
                        ))}
                      </select>
                    </div>
                  </div>
                </div>
                <div className="form-actions">
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={guardando}
                    onClick={cancelarEdicion}
                  >
                    Cancelar
                  </button>
                  <button type="submit" className="btn btn-primary" disabled={guardando}>
                    <Icono nombre="check" size={16} />
                    {guardando ? 'Guardando...' : 'Guardar cambios'}
                  </button>
                </div>
              </form>
            )}
          </section>

          {solicitudAsociada && (
            <section className="panel form-panel" aria-label="Resultado de evaluación psicolaboral">
              <div className="form-panel-head">
                <h2>Resultado de evaluación psicolaboral</h2>
                <p>Informe y observaciones registradas por el profesional evaluador.</p>
              </div>
              <dl className="detail-grid">
                <div className="detail-item">
                  <dt>Solicitud asociada</dt>
                  <dd>#{solicitudAsociada.id} · {solicitudAsociada.cargo || 'Sin cargo'}</dd>
                </div>
                <div className="detail-item">
                  <dt>Estado del proceso</dt>
                  <dd>
                    <EstadoBadge estado={solicitudAsociada.estado} />
                  </dd>
                </div>
                <div className="detail-item">
                  <dt>Profesional responsable</dt>
                  <dd>{solicitudAsociada.profesionalResponsable || 'No asignado'}</dd>
                </div>
                <div className="detail-item">
                  <dt>Fecha de solicitud</dt>
                  <dd>{String(solicitudAsociada.fechaSolicitud ?? '').slice(0, 10) || 'No registrada'}</dd>
                </div>
                <div className="detail-item">
                  <dt>Resultado de evaluación</dt>
                  <dd>
                    <strong>{evaluacionAsociada?.estadoEvaluacion || 'Pendiente de dictamen'}</strong>
                  </dd>
                </div>
                <div className="detail-item">
                  <dt>Fecha de evaluación</dt>
                  <dd>{String(evaluacionAsociada?.fechaEvaluacion ?? '').slice(0, 10) || 'Sin fecha'}</dd>
                </div>
                {solicitudAsociada.observaciones && (
                  <div className="detail-item" style={{ gridColumn: '1 / -1' }}>
                    <dt>Observaciones de la solicitud</dt>
                    <dd style={{ whiteSpace: 'pre-wrap' }}>{solicitudAsociada.observaciones}</dd>
                  </div>
                )}
                <div className="detail-item" style={{ gridColumn: '1 / -1' }}>
                  <dt>Detalle / Informe del evaluador</dt>
                  <dd style={{ whiteSpace: 'pre-wrap' }}>
                    {evaluacionAsociada?.resultado || 'El evaluador aún no ha registrado observaciones detalladas.'}
                  </dd>
                </div>
              </dl>
            </section>
          )}
        </>
      )}
    </div>
  );
}