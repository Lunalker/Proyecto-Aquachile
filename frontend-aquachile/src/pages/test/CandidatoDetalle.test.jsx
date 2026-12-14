import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import CandidatoDetalle from '../CandidatoDetalle';
import api from '../../services/api';
import * as AuthContext from '../../context/AuthContext';

vi.mock('../../services/api', () => ({
  default: {
    get: vi.fn(),
    put: vi.fn(),
  },
}));

vi.mock('../../context/AuthContext', () => ({
  useAuth: vi.fn(),
}));

const candidatoMock = {
  id: 1,
  nombre: 'María González',
  correo: 'maria@aquachile.cl',
  telefono: '912345678',
  cargoPostula: 'Jefa de Planta',
  familiaCargo: 'Operaciones',
  origen: 'Interno',
  ubicacion: 'Puerto Montt',
  unidad: 'Procesamiento',
  fechaCita: '2026-12-11',
  horaCita: '10:00',
};

describe('Vista CandidatoDetalle', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    AuthContext.useAuth.mockReturnValue({ usuario: { rol: 'ANALISTA' } });
  });

  const configurarMocksBase = ({
    candidato = candidatoMock,
    solicitudes = [],
    evaluaciones = [],
  } = {}) => {
    api.get.mockImplementation((url) => {
      if (url === '/candidatos/1') return Promise.resolve({ data: candidato });
      if (url === '/candidatos') return Promise.resolve({ data: [candidato] });
      if (url === '/solicitudes') return Promise.resolve({ data: solicitudes });
      if (url === '/evaluaciones') return Promise.resolve({ data: evaluaciones });
      return Promise.reject({ response: { status: 404 } });
    });
  };

  const renderConRuta = (id = '1') => {
    return render(
      <MemoryRouter initialEntries={[`/candidatos/${id}`]}>
        <Routes>
          <Route path="/candidatos/:idCandidato" element={<CandidatoDetalle />} />
        </Routes>
      </MemoryRouter>
    );
  };

  it('debe desplegar datos del candidato sin solicitud y mostrar botones de agendar y ver cita en Google Calendar', async () => {
    configurarMocksBase();
    renderConRuta();

    await waitFor(() => {
      expect(screen.getByText('María González')).toBeInTheDocument();
      expect(screen.getByText('maria@aquachile.cl')).toBeInTheDocument();
      expect(screen.getByText('Jefa de Planta')).toBeInTheDocument();
    });

    const linkDocumentos = screen.getByRole('link', { name: /documentos \/ cv/i });
    expect(linkDocumentos).toHaveAttribute('href', '/documentos/1');

    const linkSolicitud = screen.getByRole('link', { name: /crear solicitud/i });
    expect(linkSolicitud).toHaveAttribute('href', '/nueva-solicitud/1');

    const linkAgendar = screen.getByRole('link', { name: /agendar cita en google calendar/i });
    expect(linkAgendar.getAttribute('href')).toContain('calendar.google.com/calendar/render');

    const linkCalendar = screen.getByRole('link', { name: /ver cita en google calendar/i });
    expect(linkCalendar).toHaveAttribute('href', 'https://calendar.google.com/calendar/r/day/2026/12/11');
  });

  it('debe ocultar el botón Agendar cita cuando el candidato ya tiene solicitud asociada en curso', async () => {
    configurarMocksBase({
      solicitudes: [
        {
          id: 20,
          candidato: { id: 1 },
          cargo: 'Jefa de Planta',
          estado: 'Pendiente',
          profesionalResponsable: 'Evaluador 1',
          observaciones: 'Entrevista inicial',
        },
      ],
    });

    renderConRuta();

    await waitFor(() => {
      expect(screen.getByText('María González')).toBeInTheDocument();
      expect(screen.getByText(/entrevista inicial/i)).toBeInTheDocument();
    });

    expect(screen.queryByRole('link', { name: /agendar cita en google calendar/i })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: /ver cita en google calendar/i })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /crear solicitud/i })).not.toBeInTheDocument();
  });

  it('debe ocultar botones de Google Calendar y edición cuando la solicitud ya está finalizada', async () => {
    configurarMocksBase({
      solicitudes: [
        {
          id: 20,
          candidato: { id: 1 },
          cargo: 'Jefa de Planta',
          estado: 'Finalizada',
          profesionalResponsable: 'Evaluador 1',
        },
      ],
      evaluaciones: [
        {
          id: 30,
          solicitud: { id: 20 },
          estadoEvaluacion: 'Recomendado',
          resultado: 'Aprobada.',
          fechaEvaluacion: '2026-12-12',
        },
      ],
    });

    renderConRuta();

    await waitFor(() => {
      expect(screen.getByText('María González')).toBeInTheDocument();
      expect(screen.getByText('Recomendado')).toBeInTheDocument();
    });

    expect(screen.queryByRole('link', { name: /google calendar/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /editar candidato/i })).not.toBeInTheDocument();
  });

  it('debe permitir editar, usar opción manual en catálogo y guardar los cambios', async () => {
    configurarMocksBase();
    api.put.mockResolvedValueOnce({ data: { ...candidatoMock, nombre: 'María González Updated', unidad: 'Calidad' } });

    renderConRuta();

    await waitFor(() => expect(screen.getByText('María González')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: /editar candidato/i }));

    const inputNombre = screen.getByLabelText(/nombre completo \*/i);
    fireEvent.change(inputNombre, { target: { value: 'María González Updated' } });

    const selectUnidad = screen.getByLabelText(/unidad/i);
    fireEvent.change(selectUnidad, { target: { value: '__OTRO__' } });

    const inputUnidadManual = screen.getByLabelText(/unidad/i);
    fireEvent.change(inputUnidadManual, { target: { value: 'Calidad' } });

    fireEvent.click(screen.getByRole('button', { name: /guardar cambios/i }));

    await waitFor(() => {
      expect(api.put).toHaveBeenCalledWith(
        '/candidatos/1',
        expect.objectContaining({ nombre: 'María González Updated', unidad: 'Calidad' })
      );
      expect(screen.getByRole('status')).toHaveTextContent(/actualizaron correctamente/i);
    });
  });

  it('debe cancelar la edición restaurando los datos originales', async () => {
    configurarMocksBase();
    renderConRuta();

    await waitFor(() => expect(screen.getByText('María González')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: /editar candidato/i }));
    const inputNombre = screen.getByLabelText(/nombre completo \*/i);
    fireEvent.change(inputNombre, { target: { value: 'Cambio Temporal' } });

    fireEvent.click(screen.getByRole('button', { name: /cancelar/i }));

    expect(screen.getByText('María González')).toBeInTheDocument();
    expect(api.put).not.toHaveBeenCalled();
  });

  it('debe validar campos obligatorios antes de enviar la actualización', async () => {
    configurarMocksBase();
    renderConRuta();

    await waitFor(() => expect(screen.getByText('María González')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: /editar candidato/i }));
    fireEvent.change(screen.getByLabelText(/nombre completo \*/i), { target: { value: '' } });
    fireEvent.change(screen.getByLabelText(/correo electrónico \*/i), { target: { value: 'correo-invalido' } });

    fireEvent.click(screen.getByRole('button', { name: /guardar cambios/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/revisa los campos marcados antes de guardar/i);
    });
    expect(api.put).not.toHaveBeenCalled();
  });

  it('debe mostrar mensaje de conflicto (409) y error 400 al fallar actualización', async () => {
    configurarMocksBase();
    api.put.mockRejectedValueOnce({ response: { status: 409 } });

    renderConRuta();

    await waitFor(() => expect(screen.getByText('María González')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: /editar candidato/i }));
    fireEvent.click(screen.getByRole('button', { name: /guardar cambios/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/correo no pertenezca a otro candidato/i);
    });

    api.put.mockRejectedValueOnce({ response: { status: 400 } });
    fireEvent.click(screen.getByRole('button', { name: /guardar cambios/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/revisa los campos obligatorios/i);
    });
  });

  it('debe mostrar error 404 si el candidato no existe', async () => {
    api.get.mockRejectedValue({ response: { status: 404 } });

    renderConRuta('999');

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('No se encontró el candidato solicitado.');
    });
  });
});