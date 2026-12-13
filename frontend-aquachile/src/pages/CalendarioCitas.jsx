import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../services/api';
import { BLOQUES_HORARIOS_40_MIN } from '../utils/generarEnlaceGoogleCalendar';
import Icono from '../components/Icono';

const DIAS_SEMANA = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];
const MESES = [
  'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
  'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
];

const formatearHora = (hora) => (hora ? String(hora).slice(0, 5) : '');

function obtenerEtiquetaBloque(hora) {
  const h = formatearHora(hora);
  if (!h) return 'Sin hora';
  const bloque = BLOQUES_HORARIOS_40_MIN.find((b) => b.valor === h);
  return bloque ? bloque.etiqueta : `${h} hrs`;
}

function construirUrlVistaDiaGoogleCalendar(fechaISO) {
  if (!fechaISO) return 'https://calendar.google.com/calendar/r';
  const [anio, mes, dia] = String(fechaISO).slice(0, 10).split('-');
  if (!anio || !mes || !dia) return 'https://calendar.google.com/calendar/r';
  return `https://calendar.google.com/calendar/r/day/${anio}/${mes}/${dia}`;
}

function aFechaISO(date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export default function CalendarioCitas() {
  const hoy = useMemo(() => new Date(), []);
  const hoyISO = useMemo(() => aFechaISO(hoy), [hoy]);

  const [candidatos, setCandidatos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [actualizandoCita, setActualizandoCita] = useState(null);

  const [mesActual, setMesActual] = useState(
    () => new Date(hoy.getFullYear(), hoy.getMonth(), 1)
  );
  const [fechaSeleccionada, setFechaSeleccionada] = useState(hoyISO);

  useEffect(() => {
    let activo = true;
    async function cargar() {
      setCargando(true);
      setError('');
      try {
        const res = await api.get('/candidatos');
        if (!activo) return;
        const lista = Array.isArray(res.data) ? res.data : [];
        setCandidatos(lista.filter((c) => Boolean(c.fechaCita)));
      } catch {
        if (!activo) return;
        setError('No se pudieron cargar las citas agendadas. Verifica Spring Boot y MySQL.');
      } finally {
        if (activo) setCargando(false);
      }
    }
    cargar();
    return () => { activo = false; };
  }, []);

  async function cambiarEstadoCita(candidato, nuevoEstado) {
    setActualizandoCita(candidato.id);
    setError('');
    try {
      const respuesta = await api.put(`/candidatos/${candidato.id}/cita/estado`, { estado: nuevoEstado });
      setCandidatos((actuales) => actuales.map((item) => item.id === candidato.id
        ? { ...item, ...respuesta.data }
        : item));
    } catch {
      setError('No fue posible actualizar el estado de la cita. Comprueba tus permisos y la conexión.');
    } finally {
      setActualizandoCita(null);
    }
  }

  // Agrupa citas por fecha YYYY-MM-DD ordenadas por hora
  const citasPorFecha = useMemo(() => {
    const mapa = new Map();
    for (const c of candidatos) {
      const fecha = String(c.fechaCita).slice(0, 10);
      if (!mapa.has(fecha)) mapa.set(fecha, []);
      mapa.get(fecha).push(c);
    }
    for (const lista of mapa.values()) {
      lista.sort((a, b) =>
        formatearHora(a.horaCita).localeCompare(formatearHora(b.horaCita))
      );
    }
    return mapa;
  }, [candidatos]);

  // Calcula las celdas del mes (lunes a domingo)
  const celdasMes = useMemo(() => {
    const anio = mesActual.getFullYear();
    const mes = mesActual.getMonth();
    const primerDia = new Date(anio, mes, 1);
    const ultimoDia = new Date(anio, mes + 1, 0);

    // Convertir domingo (0) a 6 para iniciar semana en lunes
    const offsetInicio = (primerDia.getDay() + 6) % 7;
    const totalDias = ultimoDia.getDate();

    const celdas = [];
    for (let i = 0; i < offsetInicio; i++) {
      celdas.push(null);
    }
    for (let dia = 1; dia <= totalDias; dia++) {
      const d = new Date(anio, mes, dia);
      celdas.push({
        dia,
        iso: aFechaISO(d),
      });
    }
    return celdas;
  }, [mesActual]);

  const citasDelDia = citasPorFecha.get(fechaSeleccionada) || [];

  const totalCitasMes = useMemo(() => {
    const prefijo = `${mesActual.getFullYear()}-${String(mesActual.getMonth() + 1).padStart(2, '0')}`;
    let total = 0;
    for (const [fecha, lista] of citasPorFecha.entries()) {
      if (fecha.startsWith(prefijo)) total += lista.filter((c) => String(c.estadoCita || 'AGENDADA').toUpperCase() !== 'CANCELADA').length;
    }
    return total;
  }, [citasPorFecha, mesActual]);

  function cambiarMes(delta) {
    setMesActual((prev) => new Date(prev.getFullYear(), prev.getMonth() + delta, 1));
  }

  function irAHoy() {
    setMesActual(new Date(hoy.getFullYear(), hoy.getMonth(), 1));
    setFechaSeleccionada(hoyISO);
  }

  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <p className="eyebrow">AGENDA DE ENTREVISTAS</p>
          <h1 className="page-title">Calendario de citas</h1>
          <p className="page-description">
            Visualiza las entrevistas psicolaborales agendadas y ábrelas directamente en Google Calendar.
          </p>
        </div>
        <div className="heading-actions">
          <button type="button" className="btn btn-secondary" onClick={irAHoy}>
            Hoy
          </button>
          <Link to="/nuevo-candidato" className="btn btn-primary">
            <Icono nombre="mas" size={17} />Nuevo candidato
          </Link>
        </div>
      </div>

      {error && (
        <div role="alert" className="alert-box alert-box-error">
          {error}
        </div>
      )}

      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'minmax(0, 2fr) minmax(300px, 1fr)',
          gap: '1.25rem',
          alignItems: 'start',
        }}
      >
        {/* Cuadrícula mensual */}
        <section className="panel" aria-label="Calendario mensual de entrevistas">
          <div className="panel-heading">
            <div>
              <h2>
                {MESES[mesActual.getMonth()]} {mesActual.getFullYear()}
              </h2>
              <p>{totalCitasMes} entrevista(s) agendada(s) este mes</p>
            </div>
            <div style={{ display: 'flex', gap: '0.5rem' }}>
              <button
                type="button"
                className="btn btn-secondary btn-small"
                onClick={() => cambiarMes(-1)}
                aria-label="Mes anterior"
              >
                ← Anterior
              </button>
              <button
                type="button"
                className="btn btn-secondary btn-small"
                onClick={() => cambiarMes(1)}
                aria-label="Mes siguiente"
              >
                Siguiente →
              </button>
            </div>
          </div>

          {cargando ? (
            <p className="empty-state" role="status">Cargando agenda...</p>
          ) : (
            <div>
              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: 'repeat(7, 1fr)',
                  gap: '6px',
                  marginBottom: '6px',
                  textAlign: 'center',
                  fontSize: '0.75rem',
                  fontWeight: 700,
                  color: '#64748b',
                }}
              >
                {DIAS_SEMANA.map((d) => (
                  <div key={d} style={{ padding: '4px 0' }}>{d}</div>
                ))}
              </div>

              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: 'repeat(7, 1fr)',
                  gap: '6px',
                }}
              >
                {celdasMes.map((celda, idx) => {
                  if (!celda) {
                    return <div key={`vacio-${idx}`} style={{ minHeight: '84px' }} />;
                  }

                  const citas = citasPorFecha.get(celda.iso) || [];
                  const esHoy = celda.iso === hoyISO;
                  const seleccionada = celda.iso === fechaSeleccionada;

                  return (
                    <button
                      key={celda.iso}
                      type="button"
                      onClick={() => setFechaSeleccionada(celda.iso)}
                      style={{
                        minHeight: '84px',
                        padding: '6px',
                        borderRadius: '10px',
                        border: seleccionada
                          ? '2px solid #0284c7'
                          : esHoy
                            ? '1.5px solid #0f766e'
                            : '1px solid #e2e8f0',
                        background: seleccionada
                          ? '#f0f9ff'
                          : citas.length > 0
                            ? '#f8fafc'
                            : '#ffffff',
                        display: 'flex',
                        flexDirection: 'column',
                        alignItems: 'stretch',
                        justifyContent: 'space-between',
                        textAlign: 'left',
                        cursor: 'pointer',
                      }}
                    >
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                        <span
                          style={{
                            fontSize: '0.82rem',
                            fontWeight: esHoy || seleccionada ? 700 : 600,
                            color: esHoy ? '#0f766e' : '#0f172a',
                          }}
                        >
                          {celda.dia}
                        </span>
                        {citas.length > 0 && (
                          <span
                            style={{
                              fontSize: '0.68rem',
                              fontWeight: 700,
                              padding: '1px 6px',
                              borderRadius: '999px',
                              background: '#0284c7',
                              color: '#ffffff',
                            }}
                          >
                            {citas.length}
                          </span>
                        )}
                      </div>

                      <div style={{ display: 'flex', flexDirection: 'column', gap: '2px', marginTop: '4px' }}>
                        {citas.slice(0, 2).map((c) => (
                          <div
                            key={c.id}
                            style={{
                              fontSize: '0.68rem',
                              padding: '2px 4px',
                              borderRadius: '4px',
                              background: '#e0f2fe',
                              color: '#0369a1',
                              whiteSpace: 'nowrap',
                              overflow: 'hidden',
                              textOverflow: 'ellipsis',
                              fontWeight: 600,
                            }}
                          >
                            {formatearHora(c.horaCita)} {c.nombre}
                          </div>
                        ))}
                        {citas.length > 2 && (
                          <span style={{ fontSize: '0.65rem', color: '#64748b' }}>
                            +{citas.length - 2} más
                          </span>
                        )}
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>
          )}
        </section>

        {/* Detalle del día seleccionado */}
        <section className="panel" aria-label="Detalle de citas del día">
          <div className="panel-heading">
            <div>
              <h2>Citas del {fechaSeleccionada}</h2>
              <p>{citasDelDia.filter((c) => String(c.estadoCita || 'AGENDADA').toUpperCase() !== 'CANCELADA').length} vigente(s) · {citasDelDia.length} registrada(s)</p>
            </div>
          </div>

          {citasDelDia.length === 0 ? (
            <div className="empty-state">
              <strong>Sin entrevistas este día</strong>
              Selecciona otra fecha resaltada en el calendario para ver sus detalles.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
              {citasDelDia.map((c) => {
                const urlCalendar = c.fechaCita
                  ? construirUrlVistaDiaGoogleCalendar(c.fechaCita)
                  : null;

                return (
                  <article
                    key={c.id}
                    style={{
                      padding: '0.9rem',
                      borderRadius: '10px',
                      border: '1px solid #cbd5e1',
                      background: '#f8fafc',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: '0.45rem',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <div style={{ display: 'flex', gap: '0.4rem', alignItems: 'center', flexWrap: 'wrap' }}>
                        <span className="status-badge interno">
                          {obtenerEtiquetaBloque(c.horaCita)}
                        </span>
                        <span className={`status-badge ${String(c.estadoCita || 'AGENDADA').toUpperCase() === 'CANCELADA' ? 'externo' : 'interno'}`}>
                          {String(c.estadoCita || 'AGENDADA').toUpperCase() === 'CANCELADA' ? 'Cita cancelada' : 'Cita vigente'}
                        </span>
                      </div>
                      <span className="text-xs text-slate-400">#{c.id}</span>
                    </div>

                    <div>
                      <div className="table-primary">{c.nombre}</div>
                      <div className="table-secondary">{c.cargoPostula || 'Sin cargo'}</div>
                      <div className="table-secondary">{c.correo}</div>
                    </div>

                    <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', marginTop: '0.25rem' }}>
                      <Link
                        to={`/candidatos/${c.id}`}
                        className="btn btn-secondary btn-small"
                      >
                        Ver ficha
                      </Link>
                      <button
                        type="button"
                        className="btn btn-secondary btn-small"
                        disabled={actualizandoCita === c.id}
                        onClick={() => cambiarEstadoCita(
                          c,
                          String(c.estadoCita || 'AGENDADA').toUpperCase() === 'CANCELADA' ? 'AGENDADA' : 'CANCELADA'
                        )}
                      >
                        {actualizandoCita === c.id
                          ? 'Actualizando...'
                          : String(c.estadoCita || 'AGENDADA').toUpperCase() === 'CANCELADA'
                            ? 'Reactivar cita'
                            : 'Cancelar cita'}
                      </button>
                      {urlCalendar && (
                        <a
                          href={urlCalendar}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="btn btn-primary btn-small"
                        >
                          Abrir Google Calendar
                        </a>
                      )}
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}