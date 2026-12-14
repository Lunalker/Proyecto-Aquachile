import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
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
  evaluadores: [{ username: 'eval.ana', nombre: 'Ana Evaluadora' }],
  responsables: ['Carlos Analista'],
  solicitudesPorEstado: [
    { estado: 'Pendiente', cantidad: 3 },
    { estado: 'En proceso', cantidad: 4 },
    { estado: 'Finalizada', cantidad: 5 },
  ],
  cargaPorEvaluador: [
    {
      clave: 'eval.ana',
      nombre: 'Ana Evaluadora',
      total: 6,
      pendientes: 1,
      enProceso: 2,
      finalizadas: 3,
      atrasadas: 1,
    },
  ],
  cargaPorResponsable: [
    {
      clave: 'Carlos Analista',
      nombre: 'Carlos Analista',
      total: 6,
      pendientes: 1,
      enProceso: 2,
      finalizadas: 3,
      atrasadas: 0,
    },
  ],
  plazos: { enPlazo: 2, proximasVencer: 1, atrasadas: 1, sinPlazo: 2 },
  solicitudes: [
    {
      id: 1,
      codigo: 'SOL-000001',
      candidato: 'Felipe Navarro',
      cargo: 'Supervisor Planta',
      responsable: 'Carlos Analista',
      evaluador: 'Ana Evaluadora',
      estado: 'En proceso',
      fechaSolicitud: '2026-12-01',
      fechaLimite: '2026-12-10',
      situacion: 'Atrasada',
    },
    {
      id: 2,
      codigo: 'SOL-000002',
      candidato: 'Sofía Vega',
      cargo: 'Jefa Calidad',
      responsable: 'Carlos Analista',
      evaluador: 'Ana Evaluadora',
      estado: 'Pendiente',
      fechaSolicitud: '2026-12-05',
      fechaLimite: '2026-12-25',
      situacion: 'En plazo',
    },
  ],
  alertas: [
    {
      id: 1,
      codigo: 'SOL-000001',
      candidato: 'Felipe Navarro',
      cargo: 'Supervisor Planta',
      responsable: 'Carlos Analista',
      evaluador: 'Ana Evaluadora',
      fechaLimite: '2026-12-10',
      situacion: 'Atrasada',
    },
  ],
};

describe('DashboardJefatura', () => {
  beforeEach(() => vi.clearAllMocks());

  it('muestra indicadores, tablas de carga, alertas y permite filtrar y ordenar', async () => {
    api.get.mockResolvedValue({ data: respuestaDemo });
    render(<DashboardJefatura />);

    expect(await screen.findByText('Dashboard de Jefatura')).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText('12')).toBeInTheDocument());
    expect(screen.getAllByText('Ana Evaluadora').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Felipe Navarro').length).toBeGreaterThan(0);

    // Cambiar a período personalizado
    fireEvent.change(screen.getByLabelText(/período/i), {
      target: { value: 'personalizado' },
    });
    expect(await screen.findByLabelText(/desde/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/hasta/i)).toBeInTheDocument();

    // Filtrar por evaluador y estado
    fireEvent.change(screen.getByLabelText(/evaluador/i), {
      target: { value: 'eval.ana' },
    });
    fireEvent.change(screen.getByLabelText(/^estado$/i), {
      target: { value: 'En proceso' },
    });

    // Esperar a que termine la recarga tras aplicar filtros y ordenar columnas
    const botonOrdenarEstado = await screen.findByRole('button', { name: /estado ↕/i });
    fireEvent.click(botonOrdenarEstado);
    fireEvent.click(botonOrdenarEstado);

    // Limpiar filtros
    fireEvent.click(screen.getByRole('button', { name: /limpiar filtros/i }));
    await waitFor(() => {
      expect(screen.queryByLabelText(/desde/i)).not.toBeInTheDocument();
    });
  });

  it('muestra mensaje específico ante error 403 y ante falla de red', async () => {
    api.get.mockRejectedValueOnce({ response: { status: 403 } });
    render(<DashboardJefatura />);

    expect(await screen.findByRole('alert')).toHaveTextContent(/no tiene permisos/i);

    api.get.mockRejectedValueOnce(new Error('connection refused'));
    fireEvent.click(screen.getByRole('button', { name: /actualizar/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/no fue posible cargar los indicadores/i);
  });
});