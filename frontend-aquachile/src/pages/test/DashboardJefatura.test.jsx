import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import api from '../../services/api';
import DashboardJefatura from '../DashboardJefatura';

vi.mock('../../services/api', () => ({
  default: { get: vi.fn() },
}));

const respuestaDemo = {
  actualizadoEn: '2026-12-13T12:00:00',
  desde: '2026-11-14',
  hasta: '2026-12-13',
  kpis: {
    postulaciones: 12,
    solicitudesPendientes: 3,
    entrevistasAgendadas: 2,
    procesosEnCurso: 4,
    evaluacionesFinalizadas: 5,
  },
  evaluadores: [],
  responsables: [],
  solicitudesPorEstado: [
    { estado: 'Pendiente', cantidad: 3 },
    { estado: 'En proceso', cantidad: 4 },
    { estado: 'Finalizada', cantidad: 5 },
  ],
  cargaPorEvaluador: [],
  cargaPorResponsable: [],
  plazos: { enPlazo: 2, proximasVencer: 1, atrasadas: 1, sinPlazo: 2 },
  solicitudes: [],
  alertas: [],
};

describe('DashboardJefatura', () => {
  beforeEach(() => vi.clearAllMocks());

  it('muestra los indicadores entregados por el backend', async () => {
    api.get.mockResolvedValue({ data: respuestaDemo });
    render(<DashboardJefatura />);

    expect(await screen.findByText('Dashboard de Jefatura')).toBeTruthy();
    await waitFor(() => expect(screen.getByText('12')).toBeTruthy());
    expect(screen.getByText('Solicitudes pendientes')).toBeTruthy();
    expect(screen.getByText('Entrevistas agendadas')).toBeTruthy();
    expect(screen.getByText('Evaluaciones finalizadas')).toBeTruthy();
  });

  it('no presenta ceros cuando falla la conexión con el backend', async () => {
    api.get.mockRejectedValue(new Error('connection refused'));
    render(<DashboardJefatura />);

    expect(await screen.findByRole('alert')).toBeTruthy();
    expect(screen.queryByText('0')).toBeNull();
  });
});
