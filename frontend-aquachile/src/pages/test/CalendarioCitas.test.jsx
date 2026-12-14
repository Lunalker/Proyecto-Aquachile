import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import api from '../../services/api';
import CalendarioCitas from '../CalendarioCitas';

vi.mock('../../services/api', () => ({
  default: { get: vi.fn() },
}));

const hoyISO = () => {
  const hoy = new Date();
  return `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}-${String(hoy.getDate()).padStart(2, '0')}`;
};

describe('Calendario de citas', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    api.get.mockImplementation((url) => {
      if (url === '/candidatos') {
        return Promise.resolve({
          data: [
            {
              id: 31,
              nombre: 'Valentina Rojas',
              cargoPostula: 'Analista de Personas',
              correo: 'valentina.demo@demo.invalid',
              fechaCita: hoyISO(),
              horaCita: '10:00',
              origen: 'Interno',
            },
          ],
        });
      }
      return Promise.resolve({ data: [] });
    });
  });

  it('despliega las citas del día actual y permite navegar entre meses y días', async () => {
    render(
      <MemoryRouter>
        <CalendarioCitas />
      </MemoryRouter>
    );

    const coincidencias = await screen.findAllByText(/Valentina Rojas/i);
    expect(coincidencias.length).toBeGreaterThan(0);

    const linkCalendar = screen.getByRole('link', { name: /abrir google calendar/i });
    expect(linkCalendar).toHaveAttribute('target', '_blank');

    // Seleccionar día 1 del mes (sin citas)
    fireEvent.click(screen.getByRole('button', { name: /^1$/ }));
    expect(await screen.findByText(/sin entrevistas este día/i)).toBeInTheDocument();

    // Navegar entre meses y volver a Hoy
    fireEvent.click(screen.getByRole('button', { name: /mes siguiente/i }));
    fireEvent.click(screen.getByRole('button', { name: /mes anterior/i }));
    fireEvent.click(screen.getByRole('button', { name: /^hoy$/i }));

    await waitFor(() => {
      expect(screen.getByRole('link', { name: /ver ficha/i })).toHaveAttribute(
        'href',
        '/candidatos/31'
      );
    });
  });

  it('muestra alerta si falla la carga de candidatos', async () => {
    api.get.mockRejectedValueOnce(new Error('Network Error'));

    render(
      <MemoryRouter>
        <CalendarioCitas />
      </MemoryRouter>
    );

    expect(await screen.findByRole('alert')).toHaveTextContent(/no se pudieron cargar las citas/i);
  });
});