import { useEffect, useMemo, useState } from 'react';
import { obtenerDashboardJefatura } from '../services/jefatura';
import Icono from '../components/Icono';
import './DashboardJefatura.css';

const hoyLocal = () => {
  const fecha = new Date();
  const y = fecha.getFullYear();
  const m = String(fecha.getMonth() + 1).padStart(2, '0');
  const d = String(fecha.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
};

const restarDias = (fechaISO, dias) => {
  const [y, m, d] = fechaISO.split('-').map(Number);
  const fecha = new Date(y, m - 1, d);
  fecha.setDate(fecha.getDate() - dias);
  return `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}-${String(fecha.getDate()).padStart(2, '0')}`;
};

const fechaLegible = (valor) => {
  if (!valor) return 'Sin fecha';
  const fecha = new Date(`${String(valor).slice(0, 10)}T12:00:00`);
  return Number.isNaN(fecha.getTime())
    ? 'Sin fecha'
    : new Intl.DateTimeFormat('es-CL', { day: '2-digit', month: 'short', year: 'numeric' }).format(fecha);
};

const numero = (valor) => new Intl.NumberFormat('es-CL').format(Number(valor || 0));
const normalizar = (valor) => String(valor ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();

const KPI = ({ titulo, valor, descripcion, icono, tono }) => (
  <article className={`jef-kpi jef-kpi-${tono}`}>
    <div className="jef-kpi-top">
      <span>{titulo}</span>
      <span className="jef-kpi-icon"><Icono nombre={icono} size={18} /></span>
    </div>
    <strong>{valor}</strong>
    <p>{descripcion}</p>
  </article>
);

function BarrasEstado({ items = [] }) {
  const total = items.reduce((suma, item) => suma + Number(item.cantidad || 0), 0);
  return (
    <div className="jef-status-chart">
      {items.map((item) => {
        const porcentaje = total ? (Number(item.cantidad || 0) / total) * 100 : 0;
        const clase = normalizar(item.estado).replace(/\s+/g, '-');
        return (
          <div className="jef-status-row" key={item.estado}>
            <div className="jef-status-label">
              <span className={`jef-dot jef-dot-${clase}`} />
              <span>{item.estado}</span>
              <strong>{numero(item.cantidad)}</strong>
            </div>
            <div className="jef-track" role="progressbar" aria-label={`${item.estado}: ${item.cantidad}`} aria-valuemin="0" aria-valuemax={total || 1} aria-valuenow={item.cantidad}>
              <span className={`jef-fill jef-fill-${clase}`} style={{ width: `${porcentaje}%` }} />
            </div>
          </div>
        );
      })}
      {total === 0 && <p className="jef-muted">No hay solicitudes para el período y los filtros seleccionados.</p>}
    </div>
  );
}

function TablaCarga({ titulo, subtitulo, items = [], vacio }) {
  const maximo = Math.max(1, ...items.map((item) => Number(item.total || 0)));
  return (
    <section className="jef-panel">
      <div className="jef-panel-heading">
        <div>
          <h2>{titulo}</h2>
          <p>{subtitulo}</p>
        </div>
      </div>
      {items.length === 0 ? (
        <p className="jef-empty">{vacio}</p>
      ) : (
        <div className="jef-workload-list">
          {items.map((item) => (
            <div className="jef-workload-row" key={item.clave || item.nombre}>
              <div className="jef-workload-person">
                <span className="jef-avatar">{String(item.nombre || '?').trim().charAt(0).toUpperCase()}</span>
                <div>
                  <strong>{item.nombre || 'Sin asignar'}</strong>
                  <small>{numero(item.total)} solicitudes asignadas</small>
                </div>
              </div>
              <div className="jef-workload-metrics">
                <span><b>{numero(item.pendientes)}</b><small>Pendientes</small></span>
                <span><b>{numero(item.enProceso)}</b><small>En curso</small></span>
                <span><b>{numero(item.finalizadas)}</b><small>Finalizadas</small></span>
                <span className={item.atrasadas ? 'jef-metric-alert' : ''}><b>{numero(item.atrasadas)}</b><small>Atrasadas</small></span>
              </div>
              <div className="jef-workload-track"><span style={{ width: `${(Number(item.total || 0) / maximo) * 100}%` }} /></div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}

function PlazoPill({ situacion }) {
  const clase = normalizar(situacion).replace(/\s+/g, '-');
  return <span className={`jef-deadline-pill jef-deadline-${clase}`}>{situacion || 'Sin clasificar'}</span>;
}

export default function DashboardJefatura() {
  const [periodo, setPeriodo] = useState('30');
  const [hasta, setHasta] = useState(hoyLocal);
  const [desde, setDesde] = useState(() => restarDias(hoyLocal(), 29));
  const [evaluador, setEvaluador] = useState('');
  const [responsable, setResponsable] = useState('');
  const [estado, setEstado] = useState('');
  const [datos, setDatos] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [actualizacion, setActualizacion] = useState(0);
  const [orden, setOrden] = useState({ campo: 'fechaSolicitud', sentido: 'desc' });

  useEffect(() => {
    if (periodo === 'personalizado') return;
    const dias = Number(periodo);
    const hoy = hoyLocal();
    setHasta(hoy);
    setDesde(restarDias(hoy, Math.max(0, dias - 1)));
  }, [periodo]);

  useEffect(() => {
    let vigente = true;
    async function cargar() {
      setCargando(true);
      setError('');
      try {
        const respuesta = await obtenerDashboardJefatura({
          desde: desde || undefined,
          hasta: hasta || undefined,
          evaluador: evaluador || undefined,
          responsable: responsable || undefined,
          estado: estado || undefined,
        });
        if (vigente) setDatos(respuesta);
      } catch (err) {
        if (!vigente) return;
        setDatos(null);
        setError(err.response?.status === 403
          ? 'Tu cuenta no tiene permisos para consultar el dashboard de Jefatura.'
          : 'No fue posible cargar los indicadores. Comprueba la conexión con el backend y MySQL.');
      } finally {
        if (vigente) setCargando(false);
      }
    }
    cargar();
    return () => { vigente = false; };
  }, [desde, hasta, evaluador, responsable, estado, actualizacion]);

  const solicitudesOrdenadas = useMemo(() => {
    const filas = [...(datos?.solicitudes || [])];
    filas.sort((a, b) => {
      const aValor = a?.[orden.campo] || '';
      const bValor = b?.[orden.campo] || '';
      const comparacion = String(aValor).localeCompare(String(bValor), 'es', { numeric: true });
      return orden.sentido === 'asc' ? comparacion : -comparacion;
    });
    return filas;
  }, [datos, orden]);

  const cambiarOrden = (campo) => setOrden((actual) => ({
    campo,
    sentido: actual.campo === campo && actual.sentido === 'desc' ? 'asc' : 'desc',
  }));

  const limpiarFiltros = () => {
    setPeriodo('30');
    setHasta(hoyLocal());
    setDesde(restarDias(hoyLocal(), 29));
    setEvaluador('');
    setResponsable('');
    setEstado('');
  };

  const kpis = datos?.kpis || {};
  const plazo = datos?.plazos || {};
  const filtros = datos || {};
  const alertas = datos?.alertas || [];

  return (
    <div className="page-container jefatura-dashboard">
      <header className="jef-hero">
        <div>
          <p className="eyebrow">SUPERVISIÓN Y CONTROL DE GESTIÓN</p>
          <h1 className="page-title">Dashboard de Jefatura</h1>
          <p className="page-description">Supervisión y seguimiento de los procesos de evaluación psicolaboral.</p>
        </div>
        <div className="jef-hero-meta">
          <span className="jef-readonly"><Icono nombre="escudo" size={15} /> Perfil de consulta</span>
          <span>Actualizado: {datos?.actualizadoEn ? new Intl.DateTimeFormat('es-CL', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(datos.actualizadoEn)) : '—'}</span>
          <button type="button" className="btn btn-secondary btn-small" onClick={() => setActualizacion((v) => v + 1)} disabled={cargando}>
            <Icono nombre="actualizar" size={15} /> Actualizar
          </button>
        </div>
      </header>

      <section className="jef-filter-panel" aria-label="Filtros de consulta">
        <div className="jef-filter-title"><Icono nombre="filtro" size={17} /><strong>Filtros de consulta</strong></div>
        <div className="jef-filter-grid">
          <label className="field">
            <span>Período</span>
            <select value={periodo} onChange={(e) => setPeriodo(e.target.value)}>
              <option value="7">Últimos 7 días</option>
              <option value="30">Últimos 30 días</option>
              <option value="90">Últimos 90 días</option>
              <option value="personalizado">Rango personalizado</option>
            </select>
          </label>
          {periodo === 'personalizado' && (
            <>
              <label className="field"><span>Desde</span><input type="date" value={desde} max={hasta || undefined} onChange={(e) => setDesde(e.target.value)} /></label>
              <label className="field"><span>Hasta</span><input type="date" value={hasta} min={desde || undefined} onChange={(e) => setHasta(e.target.value)} /></label>
            </>
          )}
          <label className="field">
            <span>Evaluador</span>
            <select value={evaluador} onChange={(e) => setEvaluador(e.target.value)}>
              <option value="">Todos los evaluadores</option>
              {(filtros.evaluadores || []).map((item) => <option key={item.username} value={item.username}>{item.nombre}</option>)}
              <option value="SIN_ASIGNAR">Sin asignar</option>
            </select>
          </label>
          <label className="field">
            <span>Responsable</span>
            <select value={responsable} onChange={(e) => setResponsable(e.target.value)}>
              <option value="">Todos los responsables</option>
              {(filtros.responsables || []).map((item) => <option key={item} value={item}>{item}</option>)}
              <option value="SIN_RESPONSABLE">Sin responsable</option>
            </select>
          </label>
          <label className="field">
            <span>Estado</span>
            <select value={estado} onChange={(e) => setEstado(e.target.value)}>
              <option value="">Todos los estados</option>
              <option value="Pendiente">Pendiente</option>
              <option value="En proceso">En proceso</option>
              <option value="Finalizada">Finalizada</option>
            </select>
          </label>
          <div className="jef-filter-actions">
            <button type="button" className="btn btn-secondary btn-small" onClick={limpiarFiltros}>Limpiar filtros</button>
          </div>
        </div>
        <p className="jef-filter-note">
          El período se aplica a postulaciones, evaluaciones finalizadas, gráficos históricos y tabla principal. Pendientes, procesos en curso, carga y plazos reflejan la situación actual, aunque se hayan creado antes del período. Las entrevistas reflejan citas futuras registradas.
        </p>
      </section>

      {cargando && <div className="jef-state" role="status"><span className="jef-spinner" />Consultando indicadores de MySQL...</div>}
      {!cargando && error && <div className="alert-box alert-box-error" role="alert">{error}</div>}

      {!cargando && !error && datos && (
        <>
          <section className="jef-kpi-grid" aria-label="Indicadores principales">
            <KPI titulo="Postulaciones" valor={numero(kpis.postulaciones)} descripcion="Recibidas en el período seleccionado" icono="usuarios" tono="azul" />
            <KPI titulo="Solicitudes pendientes" valor={numero(kpis.solicitudesPendientes)} descripcion="Pendientes actuales, según filtros de persona" icono="reloj" tono="ambar" />
            <KPI titulo="Entrevistas agendadas" valor={numero(kpis.entrevistasAgendadas)} descripcion="Reservas futuras no canceladas" icono="calendario" tono="violeta" />
            <KPI titulo="Procesos en curso" valor={numero(kpis.procesosEnCurso)} descripcion="Procesos activos, según filtros de persona" icono="grafico" tono="celeste" />
            <KPI titulo="Evaluaciones finalizadas" valor={numero(kpis.evaluacionesFinalizadas)} descripcion="Finalizadas con resultado registrado" icono="check" tono="verde" />
          </section>

          <div className="jef-section-caption">
            <strong>Panorama de procesos</strong>
            <span>{fechaLegible(datos.desde)} – {fechaLegible(datos.hasta)}</span>
          </div>
          <div className="jef-two-column">
            <section className="jef-panel">
              <div className="jef-panel-heading">
                <div><h2>Solicitudes por estado</h2><p>Distribución de solicitudes creadas en el período</p></div>
                <Icono nombre="grafico" size={19} />
              </div>
              <BarrasEstado items={datos.solicitudesPorEstado || []} />
            </section>
            <section className="jef-panel jef-deadline-panel">
              <div className="jef-panel-heading">
                <div><h2>Control de plazos</h2><p>Solicitudes no finalizadas · situación actual</p></div>
                <Icono nombre="reloj" size={19} />
              </div>
              <div className="jef-deadline-summary">
                <div><strong>{numero(plazo.enPlazo)}</strong><span>En plazo</span></div>
                <div><strong>{numero(plazo.proximasVencer)}</strong><span>Próximas a vencer</span></div>
                <div className="jef-alert-number"><strong>{numero(plazo.atrasadas)}</strong><span>Atrasadas</span></div>
                <div><strong>{numero(plazo.sinPlazo)}</strong><span>Sin plazo definido</span></div>
              </div>
              <p className="jef-muted jef-deadline-note">Una solicitud se considera atrasada cuando no está finalizada y su fecha límite es anterior a la fecha local de Chile. Los registros antiguos sin plazo no se clasifican como atrasados.</p>
            </section>
          </div>

          <TablaCarga
            titulo="Carga de trabajo por evaluador"
            subtitulo="Distribución de solicitudes según el evaluador asignado · datos acumulados actuales"
            items={datos.cargaPorEvaluador || []}
            vacio="No hay evaluadores asignados en los registros consultados."
          />
          <TablaCarga
            titulo="Seguimiento por responsable"
            subtitulo="Agrupación independiente del responsable del proceso; no se confunde con el evaluador"
            items={datos.cargaPorResponsable || []}
            vacio="No hay responsables registrados en las solicitudes."
          />

          <section className="jef-panel jef-alert-panel">
            <div className="jef-panel-heading">
              <div><h2>Solicitudes que requieren atención</h2><p>Vista actual sin limitar por fecha de creación</p></div>
              <span className="jef-alert-counter">{numero(alertas.length)} casos</span>
            </div>
            {alertas.length === 0 ? (
              <p className="jef-empty">No hay solicitudes activas que requieran seguimiento con los filtros seleccionados.</p>
            ) : (
              <div className="jef-alert-list">
                {alertas.slice(0, 8).map((fila) => (
                  <div className="jef-alert-row" key={fila.id}>
                    <div><strong>{fila.codigo}</strong><span>{fila.candidato} · {fila.cargo || 'Cargo no informado'}</span></div>
                    <div><small>Responsable: {fila.responsable || 'Sin asignar'}</small><small>Evaluador: {fila.evaluador || 'Sin asignar'}</small></div>
                    <div><span className="jef-alert-date">Límite: {fechaLegible(fila.fechaLimite)}</span><PlazoPill situacion={fila.situacion} /></div>
                  </div>
                ))}
              </div>
            )}
          </section>

          <section className="jef-panel">
            <div className="jef-panel-heading">
              <div><h2>Seguimiento de solicitudes</h2><p>Datos mínimos para supervisión · sin informes ni antecedentes confidenciales</p></div>
              <span className="jef-table-total">{numero(solicitudesOrdenadas.length)} registros</span>
            </div>
            {solicitudesOrdenadas.length === 0 ? (
              <p className="jef-empty">No hay solicitudes para el período y los filtros seleccionados.</p>
            ) : (
              <div className="jef-table-scroll">
                <table className="jef-table">
                  <thead><tr>
                    <th>Código</th><th>Candidato</th><th>Cargo</th><th>Responsable</th><th>Evaluador</th>
                    <th><button type="button" onClick={() => cambiarOrden('estado')}>Estado ↕</button></th>
                    <th><button type="button" onClick={() => cambiarOrden('fechaSolicitud')}>Fecha solicitud ↕</button></th>
                    <th><button type="button" onClick={() => cambiarOrden('fechaLimite')}>Fecha límite ↕</button></th>
                    <th>Situación</th>
                  </tr></thead>
                  <tbody>{solicitudesOrdenadas.map((fila) => (
                    <tr key={fila.id}>
                      <td className="jef-code">{fila.codigo}</td>
                      <td>{fila.candidato || 'Sin nombre'}</td>
                      <td>{fila.cargo || 'Sin cargo'}</td>
                      <td>{fila.responsable || 'Sin asignar'}</td>
                      <td>{fila.evaluador || 'Sin asignar'}</td>
                      <td><span className={`jef-state-pill jef-state-${normalizar(fila.estado).replace(/\s+/g, '-')}`}>{fila.estado}</span></td>
                      <td>{fechaLegible(fila.fechaSolicitud)}</td>
                      <td>{fechaLegible(fila.fechaLimite)}</td>
                      <td><PlazoPill situacion={fila.situacion} /></td>
                    </tr>
                  ))}</tbody>
                </table>
              </div>
            )}
          </section>
          <p className="jef-footnote">Panel de consulta. Los cambios de evaluaciones, resultados, candidatos y solicitudes deben realizarse desde los módulos autorizados; este perfil no incorpora acciones de modificación.</p>
        </>
      )}
    </div>
  );
}
