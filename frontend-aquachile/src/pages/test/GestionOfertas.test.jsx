import { render, screen, fireEvent, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import GestionOfertas from '../GestionOfertas';
import * as apiService from '../../services/api';

vi.mock('../../services/api', () => ({
    default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), patch: vi.fn() },
    listarOfertasAdmin: vi.fn(),
    crearOfertaAdmin: vi.fn(),
    actualizarOfertaAdmin: vi.fn(),
    publicarOfertaAdmin: vi.fn(),
    despublicarOfertaAdmin: vi.fn(),
}));

const ofertasMock = [
    {
        id: 1,
        cargo: 'Jefe de Centro de Cultivo',
        categoria: 'Operaciones Mar',
        ubicacion: 'Calbuco',
        modalidad: 'Presencial',
        fechaPublicacion: '2026-11-25T10:00:00',
        cupos: 2,
        descripcion: 'Liderar operaciones de centro en mar.',
        funciones: 'Supervisar biomasa y equipos.',
        requisitos: 'Ingeniería en Acuicultura.',
        beneficios: 'Seguro complementario y bono.',
        rangoSalarial: '$2.400.000 - $2.900.000 CLP',
        estadoPublicacion: 'PUBLICADA',
        cantidadPostulaciones: 4,
    },
    {
        id: 2,
        cargo: 'Analista de Sistemas Senior',
        categoria: 'Tecnología y Sistemas',
        ubicacion: 'Puerto Montt',
        modalidad: 'Híbrida',
        fechaPublicacion: '2026-11-20T09:00:00',
        cupos: 1,
        descripcion: 'Desarrollo de plataformas internas.',
        funciones: 'Construir microservicios y frontend.',
        requisitos: 'Java 21, Spring Boot y React.',
        beneficios: 'Modalidad híbrida y seguro de salud.',
        rangoSalarial: '$1.900.000 - $2.300.000 CLP',
        estadoPublicacion: 'DESPUBLICADA',
        cantidadPostulaciones: 1,
    },
];

describe('Vista GestionOfertas', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it('renderiza el listado de ofertas y filtra por cargo, categoría, modalidad y estado', async () => {
        apiService.listarOfertasAdmin.mockResolvedValueOnce(ofertasMock);

        render(
            <MemoryRouter>
                <GestionOfertas />
            </MemoryRouter>
        );

        await waitFor(() => {
            expect(screen.getByText('Jefe de Centro de Cultivo')).toBeInTheDocument();
            expect(screen.getByText('Analista de Sistemas Senior')).toBeInTheDocument();
        });

        // Filtro por estado: Despublicada
        const selectEstado = screen.getByLabelText(/^Estado$/i);
        fireEvent.change(selectEstado, { target: { value: 'DESPUBLICADA' } });
        expect(screen.queryByText('Jefe de Centro de Cultivo')).not.toBeInTheDocument();
        expect(screen.getByText('Analista de Sistemas Senior')).toBeInTheDocument();

        // Limpiar filtros y buscar por cargo
        fireEvent.click(screen.getByRole('button', { name: /limpiar filtros/i }));
        const inputBuscar = screen.getByRole('searchbox', { name: /buscar por cargo/i });
        fireEvent.change(inputBuscar, { target: { value: 'Jefe de Centro' } });

        expect(screen.getByText('Jefe de Centro de Cultivo')).toBeInTheDocument();
        expect(screen.queryByText('Analista de Sistemas Senior')).not.toBeInTheDocument();
    });

    it('valida campos obligatorios y cupos inválidos antes de enviar el formulario', async () => {
        apiService.listarOfertasAdmin.mockResolvedValueOnce([]);

        render(
            <MemoryRouter>
                <GestionOfertas />
            </MemoryRouter>
        );

        await waitFor(() => expect(apiService.listarOfertasAdmin).toHaveBeenCalled());

        fireEvent.click(screen.getByRole('button', { name: /nueva oferta laboral/i }));

        const dialog = screen.getByRole('dialog');
        const inputCupos = within(dialog).getByLabelText(/cantidad de cupos/i);
        fireEvent.change(inputCupos, { target: { value: '0' } });

        fireEvent.click(within(dialog).getByRole('button', { name: /registrar oferta/i }));

        expect(await within(dialog).findByText(/el cargo es obligatorio/i)).toBeInTheDocument();
        expect(within(dialog).getByText(/número entero válido entre 1 y 999/i)).toBeInTheDocument();
        expect(apiService.crearOfertaAdmin).not.toHaveBeenCalled();
    });

    it('crea una nueva oferta con todos los campos obligatorios y actualiza la interfaz', async () => {
        apiService.listarOfertasAdmin.mockResolvedValueOnce([]);
        apiService.crearOfertaAdmin.mockResolvedValueOnce({
            id: 10,
            cargo: 'Especialista Ambiental',
            categoria: 'Salud y Medioambiente',
            ubicacion: 'Chiloé',
            modalidad: 'Remota',
            fechaPublicacion: '2026-11-29T00:00:00',
            cupos: 2,
            descripcion: 'Gestión ambiental en centros.',
            funciones: 'Auditar cumplimiento normativo.',
            requisitos: 'Ingeniería Ambiental.',
            beneficios: 'Seguro de salud y bono anual.',
            rangoSalarial: '$1.800.000 - $2.100.000 CLP',
            estadoPublicacion: 'PUBLICADA',
            cantidadPostulaciones: 0,
        });

        render(
            <MemoryRouter>
                <GestionOfertas />
            </MemoryRouter>
        );

        await waitFor(() => expect(apiService.listarOfertasAdmin).toHaveBeenCalled());

        fireEvent.click(screen.getByRole('button', { name: /nueva oferta laboral/i }));
        const dialog = screen.getByRole('dialog');

        fireEvent.change(within(dialog).getByLabelText(/1\. cargo/i), { target: { value: 'Especialista Ambiental' } });
        fireEvent.change(within(dialog).getByLabelText(/2\. categoría o familia/i), { target: { value: 'Salud y Medioambiente' } });
        fireEvent.change(within(dialog).getByLabelText(/3\. ubicación/i), { target: { value: 'Chiloé' } });
        fireEvent.change(within(dialog).getByLabelText(/4\. modalidad/i), { target: { value: 'Remota' } });
        fireEvent.change(within(dialog).getByLabelText(/5\. fecha de publicación/i), { target: { value: '2026-11-29' } });
        fireEvent.change(within(dialog).getByLabelText(/6\. cantidad de cupos/i), { target: { value: '2' } });
        fireEvent.change(within(dialog).getByLabelText(/11\. sueldo o rango salarial/i), { target: { value: '$1.800.000 - $2.100.000 CLP' } });
        fireEvent.change(within(dialog).getByLabelText(/7\. descripción/i), { target: { value: 'Gestión ambiental en centros.' } });
        fireEvent.change(within(dialog).getByLabelText(/8\. funciones principales/i), { target: { value: 'Auditar cumplimiento normativo.' } });
        fireEvent.change(within(dialog).getByLabelText(/9\. requisitos/i), { target: { value: 'Ingeniería Ambiental.' } });
        fireEvent.change(within(dialog).getByLabelText(/10\. beneficios/i), { target: { value: 'Seguro de salud y bono anual.' } });

        fireEvent.click(within(dialog).getByRole('button', { name: /registrar oferta/i }));

        await waitFor(() => {
            expect(apiService.crearOfertaAdmin).toHaveBeenCalledTimes(1);
            expect(screen.getByText('Especialista Ambiental')).toBeInTheDocument();
            expect(screen.getByRole('status')).toHaveTextContent(/creada correctamente/i);
        });
    });

    it('edita una oferta existente y refleja los cambios en el listado', async () => {
        apiService.listarOfertasAdmin.mockResolvedValueOnce(ofertasMock);
        apiService.actualizarOfertaAdmin.mockResolvedValueOnce({
            ...ofertasMock[0],
            cargo: 'Jefe de Centro de Cultivo Senior',
            cupos: 4,
        });

        render(
            <MemoryRouter>
                <GestionOfertas />
            </MemoryRouter>
        );

        await waitFor(() => expect(screen.getByText('Jefe de Centro de Cultivo')).toBeInTheDocument());

        const botonesEditar = screen.getAllByRole('button', { name: /^Editar$/i });
        fireEvent.click(botonesEditar[0]);

        const dialog = screen.getByRole('dialog');
        fireEvent.change(within(dialog).getByLabelText(/1\. cargo/i), {
            target: { value: 'Jefe de Centro de Cultivo Senior' },
        });
        fireEvent.change(within(dialog).getByLabelText(/6\. cantidad de cupos/i), {
            target: { value: '4' },
        });

        fireEvent.click(within(dialog).getByRole('button', { name: /guardar cambios/i }));

        await waitFor(() => {
            expect(apiService.actualizarOfertaAdmin).toHaveBeenCalledWith(
                1,
                expect.objectContaining({
                    cargo: 'Jefe de Centro de Cultivo Senior',
                    cupos: 4,
                })
            );
            expect(screen.getByText('Jefe de Centro de Cultivo Senior')).toBeInTheDocument();
        });
    });

    it('solicita confirmación antes de publicar o despublicar y actualiza el estado', async () => {
        apiService.listarOfertasAdmin.mockResolvedValueOnce(ofertasMock);
        apiService.despublicarOfertaAdmin.mockResolvedValueOnce({
            ...ofertasMock[0],
            estadoPublicacion: 'DESPUBLICADA',
        });
        apiService.publicarOfertaAdmin.mockResolvedValueOnce({
            ...ofertasMock[1],
            estadoPublicacion: 'PUBLICADA',
        });

        render(
            <MemoryRouter>
                <GestionOfertas />
            </MemoryRouter>
        );

        await waitFor(() => expect(screen.getByText('Jefe de Centro de Cultivo')).toBeInTheDocument());

        // Despublicar oferta 1
        fireEvent.click(screen.getByRole('button', { name: /^Despublicar$/i }));
        const dialogDesp = screen.getByRole('dialog');
        fireEvent.click(within(dialogDesp).getByRole('button', { name: /confirmar despublicación/i }));

        await waitFor(() => {
            expect(apiService.despublicarOfertaAdmin).toHaveBeenCalledWith(1);
            expect(screen.getByRole('status')).toHaveTextContent(/despublicada y retirada del portal público/i);
        });

        // Publicar oferta 2
        fireEvent.click(screen.getByRole('button', { name: /^Publicar$/i }));
        const dialogPub = screen.getByRole('dialog');
        fireEvent.click(within(dialogPub).getByRole('button', { name: /confirmar publicación/i }));

        await waitFor(() => {
            expect(apiService.publicarOfertaAdmin).toHaveBeenCalledWith(2);
            expect(screen.getByRole('status')).toHaveTextContent(/ya es visible en el portal público/i);
        });
    });

    it('muestra alerta cuando falla la carga desde la API', async () => {
        apiService.listarOfertasAdmin.mockRejectedValueOnce(new Error('Network Error'));

        render(
            <MemoryRouter>
                <GestionOfertas />
            </MemoryRouter>
        );

        await waitFor(() => {
            expect(screen.getByRole('alert')).toHaveTextContent(/no fue posible cargar las ofertas laborales/i);
        });
    });
});