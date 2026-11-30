import { useState } from 'react';
import {
  BLOQUES_HORARIOS_40_MIN,
  construirUrlGoogleCalendar,
} from '../utils/generarEnlaceGoogleCalendar';

export default function AgendarCitaCalendar({
  nombreCandidato,
  correoCandidato,
  cargo,
  ubicacion,
  fechaCita,
  horaCita,
  onChangeFecha,
  onChangeHora,
}) {
  const [fechaInterna, setFechaInterna] = useState('');
  const [horaInterna, setHoraInterna] = useState('10:00');

  const fechaActual = fechaCita !== undefined ? fechaCita : fechaInterna;
  const horaActual = horaCita !== undefined ? horaCita : horaInterna;

  function manejarFecha(nuevaFecha) {
    setFechaInterna(nuevaFecha);
    if (onChangeFecha) onChangeFecha(nuevaFecha);
    // Si elige fecha y aún no hay hora seleccionada, asignar el primer bloque por defecto
    if (nuevaFecha && !horaActual) {
      const bloqueDefault = BLOQUES_HORARIOS_40_MIN[0]?.valor || '10:00';
      setHoraInterna(bloqueDefault);
      if (onChangeHora) onChangeHora(bloqueDefault);
    }
  }

  function manejarHora(nuevaHora) {
    setHoraInterna(nuevaHora);
    if (onChangeHora) onChangeHora(nuevaHora);
  }

  const urlGoogle =
    fechaActual && horaActual
      ? construirUrlGoogleCalendar({
          nombreCandidato,
          correoCandidato,
          cargo,
          ubicacion,
          fecha: fechaActual,
          horaInicio: horaActual,
        })
      : null;

  return (
    <div
      style={{
        padding: '1rem 1.15rem',
        borderRadius: '12px',
        border: '1px solid #99f6e4',
        background: '#f0fdfa',
      }}
    >
      <div style={{ marginBottom: '0.75rem' }}>
        <strong style={{ display: 'block', color: '#0f172a', fontSize: '0.98rem' }}>
          Apartar cita en Google Calendar
        </strong>
        <small style={{ color: '#475569' }}>
          Selecciona el día y el bloque horario (40 min) para agendar a{' '}
          <strong>{nombreCandidato || 'Postulante'}</strong> (Postulante).
        </small>
      </div>

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.85rem', alignItems: 'flex-end' }}>
        <div className="field" style={{ margin: 0, minWidth: '170px' }}>
          <label htmlFor="cita-fecha">Fecha de la cita</label>
          <input
            id="cita-fecha"
            type="date"
            value={fechaActual}
            onChange={(e) => manejarFecha(e.target.value)}
          />
        </div>

        <div className="field" style={{ margin: 0, minWidth: '190px' }}>
          <label htmlFor="cita-hora">Horario disponible</label>
          <select
            id="cita-hora"
            value={horaActual || BLOQUES_HORARIOS_40_MIN[0]?.valor || '10:00'}
            onChange={(e) => manejarHora(e.target.value)}
          >
            {BLOQUES_HORARIOS_40_MIN.map((b) => (
              <option key={b.valor} value={b.valor}>
                {b.etiqueta}
              </option>
            ))}
          </select>
        </div>

        {urlGoogle && (
          <a
            href={urlGoogle}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-primary"
            style={{ background: '#047857', borderColor: '#047857' }}
          >
            Apartar en Google Calendar
          </a>
        )}
      </div>
    </div>
  );
}