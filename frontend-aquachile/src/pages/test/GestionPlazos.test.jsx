import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import api from '../../services/api';
import GestionPlazos from '../GestionPlazos';

vi.mock('../../services/api', () => ({
  default: {
    get: vi.fn(),
    put: vi.fn(),
  },
}));

describe('GestionPlazos', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    api.get.mockImplementation((url) => {
      if (url === '/solicitudes') {
        return Promise.resolve({
          data: [
            {
              id: 7,
              candidato: { nombre: 'Andrés Morales' },
              profesionalResponsable: 'Analista Uno',
              evaluadorAsignado: 'eval.uno',
              estado: 'En proceso',
              fechaLimite: '2026-12-20',
            },
          ],
        });
      }
      if (url === '/usuarios/evaluadores') {
        return Promise.resolve({
          data: [
            { id: 1, username: 'eval.uno', nombreCompleto: 'Psicóloga Uno' },
            { id: 2, username: 'eval.dos', nombreCompleto: 'Psicólogo Dos' },
          ],
        });
      }
      return Promise.resolve({ data: [] });
    });
  });

  it('carga las solicitudes y permite guardar asignación de evaluador y responsable', async () => {
    api.put.mockResolvedValueOnce({
      data: {
        evaluadorAsignado: 'eval.dos',
        profesionalResponsable: 'Analista Dos',
      },
    });

    render(<GestionPlazos />);

    expect(await screen.findByText('SOL-000007')).toBeInTheDocument();
    expect(screen.getByText('Andrés Morales')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/responsable solicitud 7/i), {
      target: { value: 'Analista Dos' },
    });
    fireEvent.change(screen.getByLabelText(/evaluador solicitud 7/i), {
      target: { value: 'eval.dos' },
    });

    fireEvent.click(screen.getByRole('button', { name: /guardar asignación/i }));

    await waitFor(() => {
      expect(api.put).toHaveBeenCalledWith('/solicitudes/7/asignacion', {
        evaluadorAsignado: 'eval.dos',
        profesionalResponsable: 'Analista Dos',
      });
      expect(screen.getByRole('status')).toHaveTextContent(/asignación de la solicitud #7 actualizada/i);
    });
  });

  it('permite actualizar la fecha límite y maneja errores de API', async () => {
    api.put.mockResolvedValueOnce({ data: { fechaLimite: '2026-12-28' } });

    render(<GestionPlazos />);

    expect(await screen.findByText('SOL-000007')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/fecha límite solicitud 7/i), {
      target: { value: '2026-12-28' },
    });
    fireEvent.click(screen.getByRole('button', { name: /guardar plazo/i }));

    await waitFor(() => {
      expect(api.put).toHaveBeenCalledWith('/solicitudes/7/plazo', { fechaLimite: '2026-12-28' });
      expect(screen.getByRole('status')).toHaveTextContent(/plazo de la solicitud #7 actualizado/i);
    });

    // Simular error al guardar plazo
    api.put.mockRejectedValueOnce({ response: { data: { error: 'Fecha inválida' } } });
    fireEvent.click(screen.getByRole('button', { name: /guardar plazo/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Fecha inválida');
  });

  it('muestra alerta si falla la carga inicial y mensaje vacío si no hay registros', async () => {
    api.get.mockRejectedValueOnce(new Error('Error de red'));
    render(<GestionPlazos />);
    expect(await screen.findByRole('alert')).toHaveTextContent(/no se pudieron cargar las solicitudes/i);

    api.get.mockImplementation((url) =>
      Promise.resolve({ data: url === '/solicitudes' ? [] : [] })
    );
    fireEvent.click(screen.getByRole('button', { name: /actualizar/i }));
    expect(await screen.findByText(/no existen solicitudes registradas/i)).toBeInTheDocument();
  });
});