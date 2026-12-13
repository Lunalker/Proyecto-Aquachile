import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import api from '../../services/api';
import CalendarioCitas from '../CalendarioCitas';

vi.mock('../../services/api', () => ({
  default: { get: vi.fn(), put: vi.fn() },
}));

const hoyISO = () => {
  const hoy = new Date();
  return `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}-${String(hoy.getDate()).padStart(2, '0')}`;
};

describe('Calendario de citas', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    api.get.mockResolvedValue({ data: [{
      id: 31,
      nombre: 'Valentina Rojas',
      cargoPostula: 'Analista de Personas',
      correo: 'valentina.demo@demo.invalid',
      fechaCita: hoyISO(),
      horaCita: '10:00',
      estadoCita: 'AGENDADA',
    }] });
  });

  it('permite cancelar una cita y luego reactivarla', async () => {
    api.put.mockImplementation((_url, payload) => Promise.resolve({ data: {
      candidatoId: 31,
      fechaCita: hoyISO(),
      horaCita: '10:00',
      estadoCita: payload.estado,
    } }));
    render(<MemoryRouter><CalendarioCitas /></MemoryRouter>);

    fireEvent.click(await screen.findByRole('button', { name: /cancelar cita/i }));
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/candidatos/31/cita/estado', { estado: 'CANCELADA' }));
    expect(await screen.findByText('Cita cancelada')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /reactivar cita/i }));
    await waitFor(() => expect(api.put).toHaveBeenLastCalledWith('/candidatos/31/cita/estado', { estado: 'AGENDADA' }));
    expect(await screen.findByText('Cita vigente')).toBeInTheDocument();
  });
});
