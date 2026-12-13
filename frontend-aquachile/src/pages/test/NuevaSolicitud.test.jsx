import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import NuevaSolicitud from '../NuevaSolicitud';
import api, * as apiService from '../../services/api';

vi.mock('../../services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
  },
  listarPostulacionesCandidato: vi.fn(),
}));

const evaluadoresDemo = [
  { id: 9, nombreCompleto: 'Diego Morales', username: 'diego.eval' },
];

describe('Vista NuevaSolicitud', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    api.get.mockImplementation((ruta) => (
      ruta === '/usuarios/evaluadores'
        ? Promise.resolve({ data: evaluadoresDemo })
        : Promise.resolve({ data: null })
    ));
    apiService.listarPostulacionesCandidato.mockResolvedValue([]);
  });

  const renderConRuta = () => render(
    <MemoryRouter initialEntries={['/nueva-solicitud/5']}>
      <Routes>
        <Route path="/nueva-solicitud/:idCandidato" element={<NuevaSolicitud />} />
        <Route path="/solicitudes" element={<div>Listado de Solicitudes</div>} />
        <Route path="/" element={<div>Panel Principal</div>} />
      </Routes>
    </MemoryRouter>
  );

  async function completarEvaluador() {
    await screen.findByRole('option', { name: /Diego Morales/ });
    fireEvent.change(screen.getByLabelText(/evaluador asignado/i), { target: { value: 'diego.eval' } });
  }

  it('registra una solicitud con evaluador y plazo opcional, y redirige', async () => {
    api.post.mockResolvedValueOnce({ data: { id: 1 } });
    renderConRuta();

    await completarEvaluador();
    fireEvent.change(screen.getByLabelText(/cargo a evaluar/i), { target: { value: 'Jefe de Turno' } });
    fireEvent.change(screen.getByLabelText(/familia de cargo/i), { target: { value: 'Producción' } });
    fireEvent.change(screen.getByLabelText(/profesional responsable/i), { target: { value: 'Psicólogo Juan' } });
    fireEvent.change(screen.getByLabelText(/observaciones iniciales/i), { target: { value: 'Prioridad alta' } });
    fireEvent.click(screen.getByRole('button', { name: /guardar solicitud/i }));

    await waitFor(() => {
      expect(api.post).toHaveBeenCalledWith('/solicitudes', {
        cargo: 'Jefe de Turno',
        familiaCargo: 'Producción',
        profesionalResponsable: 'Psicólogo Juan',
        evaluadorAsignado: 'diego.eval',
        fechaLimite: null,
        observaciones: 'Prioridad alta',
        candidato: { id: 5 },
      });
      expect(screen.getByText('Listado de Solicitudes')).toBeInTheDocument();
    });
  });

  it('precarga datos y vincula postulacionId cuando el candidato tiene postulación', async () => {
    apiService.listarPostulacionesCandidato.mockResolvedValueOnce([{
      id: 42,
      ofertaCargo: 'Especialista en Salud de Peces',
      ofertaCategoria: 'Salud y Medioambiente',
    }]);
    api.post.mockResolvedValueOnce({ data: { id: 2 } });
    renderConRuta();

    await completarEvaluador();
    await waitFor(() => {
      expect(screen.getByLabelText(/cargo a evaluar/i)).toHaveValue('Especialista en Salud de Peces');
      expect(screen.getByLabelText(/familia de cargo/i)).toHaveValue('Salud y Medioambiente');
    });
    fireEvent.change(screen.getByLabelText(/profesional responsable/i), { target: { value: 'Psicólogo Juan' } });
    fireEvent.click(screen.getByRole('button', { name: /guardar solicitud/i }));

    await waitFor(() => {
      expect(api.post).toHaveBeenCalledWith('/solicitudes', {
        cargo: 'Especialista en Salud de Peces',
        familiaCargo: 'Salud y Medioambiente',
        profesionalResponsable: 'Psicólogo Juan',
        evaluadorAsignado: 'diego.eval',
        fechaLimite: null,
        observaciones: '',
        candidato: { id: 5 },
        postulacionId: 42,
      });
    });
  });

  it('muestra error de permisos cuando backend responde 403', async () => {
    api.post.mockRejectedValueOnce({ response: { status: 403 } });
    renderConRuta();
    await completarEvaluador();
    fireEvent.change(screen.getByLabelText(/cargo a evaluar/i), { target: { value: 'Jefe de Turno' } });
    fireEvent.change(screen.getByLabelText(/familia de cargo/i), { target: { value: 'Producción' } });
    fireEvent.change(screen.getByLabelText(/profesional responsable/i), { target: { value: 'Psicólogo Juan' } });
    fireEvent.click(screen.getByRole('button', { name: /guardar solicitud/i }));

    await waitFor(() => expect(screen.getByRole('alert')).toHaveTextContent('No tienes permisos para crear solicitudes.'));
  });

  it('permite cancelar y volver al panel principal', () => {
    renderConRuta();
    fireEvent.click(screen.getByRole('button', { name: /cancelar/i }));
    expect(screen.getByText('Panel Principal')).toBeInTheDocument();
  });
});
