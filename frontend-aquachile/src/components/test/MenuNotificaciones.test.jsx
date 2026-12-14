import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import api from '../../services/api';
import MenuNotificaciones from '../MenuNotificaciones';

const mockNavigate = vi.fn();

vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom');
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  };
});

vi.mock('../../services/api', () => ({
  default: { get: vi.fn() },
}));

describe('MenuNotificaciones', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('carga postulaciones, muestra el contador sin leer y permite marcar todo como leído', async () => {
    api.get.mockResolvedValue({
      data: [
        {
          id: 101,
          candidatoId: 55,
          candidatoNombre: 'Camila Soto',
          ofertaCargo: 'Ingeniera de Cultivos',
          fechaPostulacion: '2026-12-13T10:30:00',
        },
        {
          id: 102,
          candidatoNombre: 'Diego Muñoz',
          cargoOferta: 'Jefe de Turno',
          fechaPostulacion: 'fecha-invalida',
        },
      ],
    });

    render(
      <MemoryRouter>
        <MenuNotificaciones />
      </MemoryRouter>
    );

    const botonCampana = await screen.findByRole('button', {
      name: /notificaciones de postulaciones \(2 sin leer\)/i,
    });
    fireEvent.click(botonCampana);

    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    expect(screen.getByText('Camila Soto')).toBeInTheDocument();
    expect(screen.getByText('Diego Muñoz')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /marcar todo leído/i }));

    await waitFor(() => {
      expect(screen.getByText('Todas revisadas')).toBeInTheDocument();
    });
  });

  it('navega al detalle del candidato o a solicitudes al hacer clic y cierra con Escape o clic fuera', async () => {
    api.get.mockResolvedValue({
      data: [
        {
          id: 201,
          candidatoId: 88,
          candidatoNombre: 'Laura Pérez',
          ofertaCargo: 'Analista Calidad',
        },
        {
          id: 202,
          candidatoNombre: 'Postulante Sin ID',
          cargo: 'Operario Planta',
        },
      ],
    });

    render(
      <MemoryRouter>
        <MenuNotificaciones />
      </MemoryRouter>
    );

    const botonCampana = await screen.findByRole('button', {
      name: /notificaciones de postulaciones \(2 sin leer\)/i,
    });

    // Abrir y cerrar con Escape
    fireEvent.click(botonCampana);
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    fireEvent.keyDown(window, { key: 'Escape' });
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();

    // Abrir y cerrar con clic fuera
    fireEvent.click(botonCampana);
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    fireEvent.mouseDown(document.body);
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();

    // Clic en postulación con candidatoId
    fireEvent.click(botonCampana);
    fireEvent.click(await screen.findByText('Laura Pérez'));
    expect(mockNavigate).toHaveBeenCalledWith('/candidatos/88');

    // Clic en postulación sin candidatoId
    fireEvent.click(botonCampana);
    fireEvent.click(await screen.findByText('Postulante Sin ID'));
    expect(mockNavigate).toHaveBeenCalledWith('/solicitudes');
  });

  it('muestra estado vacío cuando no hay postulaciones externas', async () => {
    api.get.mockResolvedValue({ data: [] });

    render(
      <MemoryRouter>
        <MenuNotificaciones />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole('button', { name: /notificaciones de postulaciones/i }));
    expect(await screen.findByText(/aún no hay postulaciones desde el portal externo/i)).toBeInTheDocument();
  });
});