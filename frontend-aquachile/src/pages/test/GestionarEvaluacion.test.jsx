import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import GestionarEvaluacion from '../GestionarEvaluacion';
import api, * as apiService from '../../services/api';

vi.mock('../../services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
  },
  obtenerAnalisisCv: vi.fn(),
  obtenerAnalisisValidadoSolicitud: vi.fn(),
  listarPostulacionesCandidato: vi.fn(),
  obtenerAnalisisPostulacion: vi.fn(),
}));

const solicitudMock = {
  id: 10,
  cargo: 'Analista de Datos',
  familiaCargo: 'TI',
  profesionalResponsable: 'Evaluador Demo',
  fechaSolicitud: '2026-11-29',
  estado: 'Pendiente',
  candidato: {
    id: 5,
    nombre: 'Postulante Prueba',
    correo: 'postulante@ejemplo.cl',
  },
};

describe('Vista GestionarEvaluacion', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    api.get.mockImplementation((url) => {
      if (url.includes('/solicitudes/10')) return Promise.resolve({ data: solicitudMock });
      if (url.includes('/solicitudes')) return Promise.resolve({ data: [solicitudMock] });
      return Promise.resolve({ data: [] });
    });
    apiService.obtenerAnalisisValidadoSolicitud.mockResolvedValue(null);
    apiService.listarPostulacionesCandidato.mockResolvedValue([]);
    apiService.obtenerAnalisisPostulacion.mockResolvedValue(null);
    apiService.obtenerAnalisisCv.mockResolvedValue(null);
  });

  const renderConRuta = () => {
    return render(
      <MemoryRouter initialEntries={['/evaluar/10']}>
        <Routes>
          <Route path="/evaluar/:idSolicitud" element={<GestionarEvaluacion />} />
          <Route path="/solicitudes" element={<div>Listado de Solicitudes</div>} />
        </Routes>
      </MemoryRouter>
    );
  };

  it('debe enviar la evaluación, actualizar el estado y redirigir a solicitudes', async () => {
    api.put.mockResolvedValueOnce({ data: { id: 10, estado: 'En proceso' } });
    api.post.mockResolvedValueOnce({ data: { id: 1 } });

    renderConRuta();

    await waitFor(() => {
      expect(screen.getByText('Postulante Prueba')).toBeInTheDocument();
    });

    fireEvent.change(screen.getByLabelText(/estado de la solicitud/i), {
      target: { value: 'En proceso' },
    });
    fireEvent.change(screen.getByLabelText(/categoría del evaluado/i), {
      target: { value: 'Recomendado con observaciones' },
    });
    fireEvent.change(screen.getByLabelText(/resultado y observaciones/i), {
      target: { value: 'Candidato cumple con el perfil solicitado.' },
    });

    fireEvent.click(screen.getByRole('button', { name: /guardar evaluación/i }));

    await waitFor(() => {
      expect(api.post).toHaveBeenCalledWith('/evaluaciones', {
        resultado: 'Candidato cumple con el perfil solicitado.',
        estadoEvaluacion: 'Recomendado con observaciones',
        solicitud: { id: 10 },
      });

      expect(api.put).toHaveBeenCalledWith(
        '/solicitudes/10/estado',
        'En proceso',
        { headers: { 'Content-Type': 'text/plain' } }
      );

      expect(screen.getByText('Listado de Solicitudes')).toBeInTheDocument();
    });
  });

  it('debe mostrar mensaje de error si el usuario carece de permisos (403)', async () => {
    api.put.mockRejectedValueOnce({ response: { status: 403 } });
    api.post.mockRejectedValueOnce({ response: { status: 403 } });

    renderConRuta();

    await waitFor(() => {
      expect(screen.getByText('Postulante Prueba')).toBeInTheDocument();
    });

    fireEvent.change(screen.getByLabelText(/resultado y observaciones/i), {
      target: { value: 'Prueba de permiso' },
    });
    fireEvent.click(screen.getByRole('button', { name: /guardar evaluación/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('No tienes permisos para gestionar evaluaciones.');
    });
  });

  it('debe mostrar aviso detallado si falla la actualización de estado tras crear la evaluación', async () => {
    api.post.mockResolvedValueOnce({ data: { id: 1 } });
    api.put.mockRejectedValueOnce({ response: { status: 500 } });

    renderConRuta();

    await waitFor(() => {
      expect(screen.getByText('Postulante Prueba')).toBeInTheDocument();
    });

    fireEvent.change(screen.getByLabelText(/resultado y observaciones/i), {
      target: { value: 'Observación de prueba' },
    });
    fireEvent.click(screen.getByRole('button', { name: /guardar evaluación/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/no tienes permisos para gestionar evaluaciones/i);
    });
  });

  it('debe permitir volver sin guardar a /solicitudes', async () => {
    renderConRuta();

    await waitFor(() => {
      expect(screen.getByText('Postulante Prueba')).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole('button', { name: /volver sin guardar/i }));
    expect(screen.getByText('Listado de Solicitudes')).toBeInTheDocument();
  });
});