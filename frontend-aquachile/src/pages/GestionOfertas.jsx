import { useCallback, useEffect, useMemo, useState } from 'react';
import {
    actualizarOfertaAdmin,
    crearOfertaAdmin,
    despublicarOfertaAdmin,
    listarOfertasAdmin,
    publicarOfertaAdmin,
} from '../services/api';
import TarjetaIndicador from '../components/TarjetaIndicador';
import Icono from '../components/Icono';
import {
    CATALOGO_CARGOS,
    FAMILIAS_CARGO_BASE,
    UBICACIONES_BASE,
    buscarInfoCargo,
    combinarOpcionesUnicas,
} from '../constants/catalogosCargos';

const MODALIDADES_PERMITIDAS = ['Presencial', 'Híbrida', 'Remota'];

const CATEGORIAS_EXTRA = [
    'Operaciones Mar',
    'Procesos y Planta',
    'Salud y Medioambiente',
    'Tecnología y Sistemas',
    'Administración y Finanzas',
    'Logística y Cadena de Suministro',
];

const normalizar = (valor) =>
    String(valor ?? '')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toLowerCase()
        .trim();

function fechaHoyIso() {
    return new Date().toISOString().slice(0, 10);
}

function crearFormularioInicial(oferta = null) {
    if (!oferta) {
        return {
            cargo: '',
            categoria: '',
            ubicacion: '',
            modalidad: 'Presencial',
            fechaPublicacion: fechaHoyIso(),
            cupos: '1',
            descripcion: '',
            funciones: '',
            requisitos: '',
            beneficios: '',
            rangoSalarial: '',
            estadoPublicacion: 'PUBLICADA',
        };
    }
    return {
        cargo: oferta.cargo || '',
        categoria: oferta.categoria || '',
        ubicacion: oferta.ubicacion || '',
        modalidad: MODALIDADES_PERMITIDAS.includes(oferta.modalidad)
            ? oferta.modalidad
            : oferta.modalidad || 'Presencial',
        fechaPublicacion: oferta.fechaPublicacion
            ? String(oferta.fechaPublicacion).slice(0, 10)
            : fechaHoyIso(),
        cupos: String(oferta.cupos ?? 1),
        descripcion: oferta.descripcion || '',
        funciones: oferta.funciones || '',
        requisitos: oferta.requisitos || '',
        beneficios: oferta.beneficios || '',
        rangoSalarial: oferta.rangoSalarial || '',
        estadoPublicacion: oferta.estadoPublicacion || 'PUBLICADA',
    };
}

function validarFormularioOferta(datos) {
    const errores = {};

    if (!datos.cargo.trim()) errores.cargo = 'El cargo es obligatorio.';
    else if (datos.cargo.trim().length > 150) errores.cargo = 'Máximo 150 caracteres.';

    if (!datos.categoria.trim()) errores.categoria = 'La categoría o familia es obligatoria.';
    else if (datos.categoria.trim().length > 120) errores.categoria = 'Máximo 120 caracteres.';

    if (!datos.ubicacion.trim()) errores.ubicacion = 'La ubicación es obligatoria.';
    else if (datos.ubicacion.trim().length > 150) errores.ubicacion = 'Máximo 150 caracteres.';

    if (!datos.modalidad.trim()) {
        errores.modalidad = 'La modalidad es obligatoria.';
    } else if (!MODALIDADES_PERMITIDAS.includes(datos.modalidad.trim())) {
        errores.modalidad = 'Selecciona una modalidad válida: Presencial, Híbrida o Remota.';
    }

    if (!datos.fechaPublicacion) {
        errores.fechaPublicacion = 'La fecha de publicación es obligatoria.';
    } else if (!/^\d{4}-\d{2}-\d{2}$/.test(datos.fechaPublicacion)) {
        errores.fechaPublicacion = 'Ingresa una fecha válida.';
    }

    const cuposNum = Number(datos.cupos);
    if (datos.cupos === '' || datos.cupos === null || datos.cupos === undefined) {
        errores.cupos = 'La cantidad de cupos es obligatoria.';
    } else if (!Number.isInteger(cuposNum) || cuposNum < 1 || cuposNum > 999) {
        errores.cupos = 'Los cupos deben ser un número entero válido entre 1 y 999.';
    }

    if (!datos.descripcion.trim()) errores.descripcion = 'La descripción es obligatoria.';
    if (!datos.funciones.trim()) errores.funciones = 'Las funciones principales son obligatorias.';
    if (!datos.requisitos.trim()) errores.requisitos = 'Los requisitos son obligatorios.';
    if (!datos.beneficios.trim()) errores.beneficios = 'Los beneficios son obligatorios.';

    if (!datos.rangoSalarial.trim()) {
        errores.rangoSalarial = 'El sueldo o rango salarial es obligatorio.';
    } else if (datos.rangoSalarial.trim().length > 120) {
        errores.rangoSalarial = 'Máximo 120 caracteres.';
    }

    return errores;
}

function BadgeEstadoOferta({ estado }) {
    const publicada = estado === 'PUBLICADA';
    return (
        <span
            className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-semibold ${
                publicada
                    ? 'bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-200'
                    : 'bg-amber-50 text-amber-800 ring-1 ring-inset ring-amber-200'
            }`}
        >
      <span
          className={`h-2 w-2 rounded-full ${
              publicada ? 'bg-emerald-500' : 'bg-amber-500'
          }`}
      />
            {publicada ? 'Publicada' : 'Despublicada'}
    </span>
    );
}

export default function GestionOfertas() {
    const [ofertas, setOfertas] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [errorCarga, setErrorCarga] = useState('');

    // Filtros
    const [busquedaCargo, setBusquedaCargo] = useState('');
    const [filtroCategoria, setFiltroCategoria] = useState('TODAS');
    const [filtroModalidad, setFiltroModalidad] = useState('TODAS');
    const [filtroEstado, setFiltroEstado] = useState('TODOS');

    // Mensajes de operación
    const [mensajeExito, setMensajeExito] = useState('');
    const [errorOperacion, setErrorOperacion] = useState('');

    // Modal de creación / edición
    const [modalAbierto, setModalAbierto] = useState(false);
    const [ofertaEditando, setOfertaEditando] = useState(null);
    const [formulario, setFormulario] = useState(() => crearFormularioInicial());
    const [erroresForm, setErroresForm] = useState({});
    const [guardando, setGuardando] = useState(false);

    // Modal de confirmación de cambio de estado
    const [confirmacionEstado, setConfirmacionEstado] = useState(null);
    const [procesandoEstado, setProcesandoEstado] = useState(false);

    const cargarOfertas = useCallback(async () => {
        setCargando(true);
        setErrorCarga('');
        try {
            const data = await listarOfertasAdmin();
            setOfertas(Array.isArray(data) ? data : []);
        } catch (err) {
            const status = err.response?.status;
            if (status === 401 || status === 403) {
                setErrorCarga('No cuentas con autorización para consultar las ofertas laborales.');
            } else {
                setErrorCarga('No fue posible cargar las ofertas laborales. Verifica la conexión con el backend.');
            }
        } finally {
            setCargando(false);
        }
    }, []);

    useEffect(() => {
        cargarOfertas();
    }, [cargarOfertas]);

    const categoriasDisponibles = useMemo(() => {
        const desdeOfertas = ofertas.map((o) => o.categoria).filter(Boolean);
        return combinarOpcionesUnicas(
            [...FAMILIAS_CARGO_BASE, ...CATEGORIAS_EXTRA],
            desdeOfertas
        );
    }, [ofertas]);

    const ubicacionesDisponibles = useMemo(() => {
        const desdeOfertas = ofertas.map((o) => o.ubicacion).filter(Boolean);
        return combinarOpcionesUnicas(UBICACIONES_BASE, desdeOfertas);
    }, [ofertas]);

    const modalidadesFiltroDisponibles = useMemo(() => {
        const desdeOfertas = ofertas.map((o) => o.modalidad).filter(Boolean);
        return combinarOpcionesUnicas(MODALIDADES_PERMITIDAS, desdeOfertas);
    }, [ofertas]);

    const ofertasFiltradas = useMemo(() => {
        const q = normalizar(busquedaCargo);
        return ofertas.filter((o) => {
            if (q && !normalizar(o.cargo).includes(q)) return false;
            if (
                filtroCategoria !== 'TODAS' &&
                normalizar(o.categoria) !== normalizar(filtroCategoria)
            ) {
                return false;
            }
            if (
                filtroModalidad !== 'TODAS' &&
                normalizar(o.modalidad) !== normalizar(filtroModalidad)
            ) {
                return false;
            }
            if (filtroEstado !== 'TODOS') {
                const esPub = o.estadoPublicacion === 'PUBLICADA';
                if (filtroEstado === 'PUBLICADA' && !esPub) return false;
                if (filtroEstado === 'DESPUBLICADA' && esPub) return false;
            }
            return true;
        });
    }, [ofertas, busquedaCargo, filtroCategoria, filtroModalidad, filtroEstado]);

    const metricas = useMemo(() => {
        const total = ofertas.length;
        const publicadas = ofertas.filter((o) => o.estadoPublicacion === 'PUBLICADA');
        const despublicadas = total - publicadas.length;
        const cuposActivos = publicadas.reduce((acc, o) => acc + (Number(o.cupos) || 0), 0);
        return {
            total,
            publicadas: publicadas.length,
            despublicadas,
            cuposActivos,
        };
    }, [ofertas]);

    const hayFiltrosActivos = Boolean(
        busquedaCargo ||
        filtroCategoria !== 'TODAS' ||
        filtroModalidad !== 'TODAS' ||
        filtroEstado !== 'TODOS'
    );

    function limpiarFiltros() {
        setBusquedaCargo('');
        setFiltroCategoria('TODAS');
        setFiltroModalidad('TODAS');
        setFiltroEstado('TODOS');
    }

    function abrirModalCrear() {
        setOfertaEditando(null);
        setFormulario(crearFormularioInicial());
        setErroresForm({});
        setErrorOperacion('');
        setModalAbierto(true);
    }

    function abrirModalEditar(oferta) {
        setOfertaEditando(oferta);
        setFormulario(crearFormularioInicial(oferta));
        setErroresForm({});
        setErrorOperacion('');
        setModalAbierto(true);
    }

    function cerrarModalFormulario() {
        if (guardando) return;
        setModalAbierto(false);
        setOfertaEditando(null);
        setErroresForm({});
    }

    function actualizarCampo(campo, valor) {
        setFormulario((prev) => {
            const siguiente = { ...prev, [campo]: valor };
            if (campo === 'cargo') {
                const sugerencia = buscarInfoCargo(valor);
                if (sugerencia) {
                    if (!prev.categoria.trim()) siguiente.categoria = sugerencia.familiaCargo;
                    if (!prev.ubicacion.trim()) siguiente.ubicacion = sugerencia.ubicacion;
                }
            }
            return siguiente;
        });
        if (erroresForm[campo]) {
            setErroresForm((prev) => {
                const copia = { ...prev };
                delete copia[campo];
                return copia;
            });
        }
    }

    async function manejarGuardarOferta(e) {
        e.preventDefault();
        if (guardando) return;

        const erroresValidacion = validarFormularioOferta(formulario);
        if (Object.keys(erroresValidacion).length > 0) {
            setErroresForm(erroresValidacion);
            return;
        }

        setGuardando(true);
        setErrorOperacion('');
        setMensajeExito('');

        const payload = {
            cargo: formulario.cargo.trim(),
            categoria: formulario.categoria.trim(),
            ubicacion: formulario.ubicacion.trim(),
            modalidad: formulario.modalidad.trim(),
            fechaPublicacion: formulario.fechaPublicacion,
            cupos: Number(formulario.cupos),
            descripcion: formulario.descripcion.trim(),
            funciones: formulario.funciones.trim(),
            requisitos: formulario.requisitos.trim(),
            beneficios: formulario.beneficios.trim(),
            rangoSalarial: formulario.rangoSalarial.trim(),
            estadoPublicacion: formulario.estadoPublicacion,
        };

        try {
            if (ofertaEditando) {
                const actualizada = await actualizarOfertaAdmin(ofertaEditando.id, payload);
                setOfertas((prev) =>
                    prev.map((item) => (item.id === actualizada.id ? actualizada : item))
                );
                setMensajeExito(`Oferta "${actualizada.cargo}" actualizada correctamente.`);
            } else {
                const creada = await crearOfertaAdmin(payload);
                setOfertas((prev) => [creada, ...prev]);
                setMensajeExito(`Oferta "${creada.cargo}" creada correctamente.`);
            }
            setModalAbierto(false);
            setOfertaEditando(null);
            setErroresForm({});
        } catch (err) {
            const status = err.response?.status;
            const data = err.response?.data;
            if (status === 400 && data?.errores) {
                setErroresForm(data.errores);
                setErrorOperacion(data.mensaje || 'Revisa los campos marcados en el formulario.');
            } else if (status === 403) {
                setErrorOperacion('No tienes permisos para crear o modificar ofertas laborales.');
            } else if (status === 404) {
                setErrorOperacion('La oferta laboral seleccionada ya no existe.');
            } else {
                setErrorOperacion('No se pudo guardar la oferta laboral. Verifica la conexión con el servidor.');
            }
        } finally {
            setGuardando(false);
        }
    }

    function solicitarConfirmacionCambioEstado(oferta) {
        const accion = oferta.estadoPublicacion === 'PUBLICADA' ? 'despublicar' : 'publicar';
        setErrorOperacion('');
        setConfirmacionEstado({ oferta, accion });
    }

    async function confirmarCambioEstado() {
        if (!confirmacionEstado || procesandoEstado) return;
        const { oferta, accion } = confirmacionEstado;

        setProcesandoEstado(true);
        setErrorOperacion('');
        setMensajeExito('');

        try {
            const actualizada =
                accion === 'publicar'
                    ? await publicarOfertaAdmin(oferta.id)
                    : await despublicarOfertaAdmin(oferta.id);

            setOfertas((prev) =>
                prev.map((item) => (item.id === actualizada.id ? actualizada : item))
            );
            setMensajeExito(
                accion === 'publicar'
                    ? `La oferta "${actualizada.cargo}" fue publicada y ya es visible en el portal público.`
                    : `La oferta "${actualizada.cargo}" fue despublicada y retirada del portal público.`
            );
            setConfirmacionEstado(null);
        } catch (err) {
            const status = err.response?.status;
            if (status === 403) {
                setErrorOperacion('No tienes permisos para cambiar el estado de publicación.');
            } else if (status === 404) {
                setErrorOperacion('La oferta laboral ya no existe en el sistema.');
            } else {
                setErrorOperacion('Ocurrió un error al actualizar el estado de publicación.');
            }
            setConfirmacionEstado(null);
        } finally {
            setProcesandoEstado(false);
        }
    }

    return (
        <div className="page-container">
            <div className="page-heading">
                <div>
                    <p className="eyebrow">RECLUTAMIENTO Y SELECCIÓN</p>
                    <h1 className="page-title">Gestión de ofertas laborales</h1>
                    <p className="page-description">
                        Crea, edita, publica y despublica vacantes laborales sincronizadas con el portal público de postulantes.
                    </p>
                </div>
                <div className="heading-actions">
                    <button
                        type="button"
                        className="btn btn-secondary"
                        onClick={cargarOfertas}
                        disabled={cargando}
                    >
                        Actualizar listado
                    </button>
                    <button
                        type="button"
                        className="btn btn-primary"
                        onClick={abrirModalCrear}
                    >
                        <Icono nombre="documento" size={16} />
                        Nueva oferta laboral
                    </button>
                </div>
            </div>

            {mensajeExito && (
                <div
                    role="status"
                    className="mb-4 flex items-center justify-between gap-3 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-900"
                >
                    <span>{mensajeExito}</span>
                    <button
                        type="button"
                        onClick={() => setMensajeExito('')}
                        className="text-xs font-semibold underline"
                    >
                        Cerrar
                    </button>
                </div>
            )}

            {errorOperacion && (
                <div
                    role="alert"
                    className="mb-4 flex items-center justify-between gap-3 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm font-medium text-rose-900"
                >
                    <span>{errorOperacion}</span>
                    <button
                        type="button"
                        onClick={() => setErrorOperacion('')}
                        className="text-xs font-semibold underline"
                    >
                        Cerrar
                    </button>
                </div>
            )}

            <section className="kpi-grid" aria-label="Indicadores de ofertas laborales">
                <TarjetaIndicador
                    titulo="Total ofertas"
                    valor={cargando ? '...' : errorCarga ? '—' : metricas.total}
                    descripcion="Registradas en base de datos"
                    color="azul"
                />
                <TarjetaIndicador
                    titulo="Publicadas"
                    valor={cargando ? '...' : errorCarga ? '—' : metricas.publicadas}
                    descripcion="Visibles en portal público"
                    color="verde"
                />
                <TarjetaIndicador
                    titulo="Despublicadas"
                    valor={cargando ? '...' : errorCarga ? '—' : metricas.despublicadas}
                    descripcion="Ocultas del portal público"
                    color="amarillo"
                />
                <TarjetaIndicador
                    titulo="Cupos publicados"
                    valor={cargando ? '...' : errorCarga ? '—' : metricas.cuposActivos}
                    descripcion="Vacantes abiertas activas"
                    color="celeste"
                />
            </section>

            <section className="panel filter-panel" aria-label="Filtros de ofertas laborales">
                <div className="filter-heading">
                    <Icono nombre="filtro" size={17} />
                    Filtrar ofertas laborales
                </div>
                <div className="filter-grid">
                    <div className="field">
                        <label htmlFor="buscar-oferta-cargo">Buscar por cargo</label>
                        <input
                            id="buscar-oferta-cargo"
                            type="search"
                            value={busquedaCargo}
                            onChange={(e) => setBusquedaCargo(e.target.value)}
                            placeholder="Ej: Jefe de Centro, Analista..."
                        />
                    </div>
                    <div className="field">
                        <label htmlFor="filtrar-oferta-categoria">Categoría</label>
                        <select
                            id="filtrar-oferta-categoria"
                            value={filtroCategoria}
                            onChange={(e) => setFiltroCategoria(e.target.value)}
                        >
                            <option value="TODAS">Todas las categorías</option>
                            {categoriasDisponibles.map((cat) => (
                                <option key={cat} value={cat}>
                                    {cat}
                                </option>
                            ))}
                        </select>
                    </div>
                    <div className="field">
                        <label htmlFor="filtrar-oferta-modalidad">Modalidad</label>
                        <select
                            id="filtrar-oferta-modalidad"
                            value={filtroModalidad}
                            onChange={(e) => setFiltroModalidad(e.target.value)}
                        >
                            <option value="TODAS">Todas las modalidades</option>
                            {modalidadesFiltroDisponibles.map((mod) => (
                                <option key={mod} value={mod}>
                                    {mod}
                                </option>
                            ))}
                        </select>
                    </div>
                    <div className="field">
                        <label htmlFor="filtrar-oferta-estado">Estado</label>
                        <select
                            id="filtrar-oferta-estado"
                            value={filtroEstado}
                            onChange={(e) => setFiltroEstado(e.target.value)}
                        >
                            <option value="TODOS">Todos los estados</option>
                            <option value="PUBLICADA">Publicada</option>
                            <option value="DESPUBLICADA">Despublicada</option>
                        </select>
                    </div>
                </div>
                <div className="filter-footer">
          <span aria-live="polite">
            {cargando
                ? 'Cargando ofertas laborales...'
                : errorCarga
                    ? 'Error al consultar ofertas'
                    : `${ofertasFiltradas.length} de ${ofertas.length} ofertas`}
          </span>
                    <button
                        type="button"
                        className="btn btn-secondary btn-small"
                        onClick={limpiarFiltros}
                        disabled={!hayFiltrosActivos}
                    >
                        Limpiar filtros
                    </button>
                </div>
            </section>

            <section className="panel" aria-label="Listado administrativo de ofertas">
                <div className="panel-heading">
                    <div>
                        <h2>Ofertas registradas</h2>
                        <p>Administra la información publicada y controla la visibilidad hacia los postulantes</p>
                    </div>
                    <Icono nombre="clipboard" size={19} className="text-slate-400" />
                </div>

                {cargando ? (
                    <p className="empty-state" role="status">
                        Cargando ofertas laborales...
                    </p>
                ) : errorCarga ? (
                    <div role="alert" className="empty-state">
                        {errorCarga}
                    </div>
                ) : ofertas.length === 0 ? (
                    <div className="empty-state">
            <span className="empty-icon">
              <Icono nombre="documento" size={23} />
            </span>
                        <strong>Aún no hay ofertas laborales registradas</strong>
                        <p className="mt-1">Crea la primera oferta para comenzar a recibir postulaciones.</p>
                    </div>
                ) : ofertasFiltradas.length === 0 ? (
                    <div className="empty-state">
            <span className="empty-icon">
              <Icono nombre="lupa" size={23} />
            </span>
                        <strong>No se encontraron ofertas con los filtros aplicados</strong>
                        <br />
                        <button type="button" className="link-text mt-3" onClick={limpiarFiltros}>
                            Mostrar todas las ofertas
                        </button>
                    </div>
                ) : (
                    <div className="table-scroll">
                        <table className="data-table">
                            <thead>
                            <tr>
                                <th>Cargo</th>
                                <th>Categoría / Familia</th>
                                <th>Ubicación</th>
                                <th>Modalidad</th>
                                <th>Publicación</th>
                                <th>Cupos</th>
                                <th>Rango salarial</th>
                                <th>Estado</th>
                                <th>Acciones</th>
                            </tr>
                            </thead>
                            <tbody>
                            {ofertasFiltradas.map((oferta) => {
                                const esPublicada = oferta.estadoPublicacion === 'PUBLICADA';
                                return (
                                    <tr key={oferta.id}>
                                        <td>
                                            <div className="table-primary">{oferta.cargo}</div>
                                            <div className="table-secondary">
                                                ID #{oferta.id} · {oferta.cantidadPostulaciones ?? 0} postulación(es)
                                            </div>
                                        </td>
                                        <td>{oferta.categoria}</td>
                                        <td>{oferta.ubicacion}</td>
                                        <td>{oferta.modalidad}</td>
                                        <td>{String(oferta.fechaPublicacion ?? '').slice(0, 10) || '—'}</td>
                                        <td>
                                            <strong>{oferta.cupos}</strong>
                                        </td>
                                        <td>{oferta.rangoSalarial || 'No informado'}</td>
                                        <td>
                                            <BadgeEstadoOferta estado={oferta.estadoPublicacion} />
                                        </td>
                                        <td>
                                            <div className="table-actions">
                                                <button
                                                    type="button"
                                                    className="btn btn-secondary btn-small"
                                                    onClick={() => abrirModalEditar(oferta)}
                                                >
                                                    Editar
                                                </button>
                                                <button
                                                    type="button"
                                                    className={`btn btn-small ${
                                                        esPublicada ? 'btn-secondary' : 'btn-primary'
                                                    }`}
                                                    onClick={() => solicitarConfirmacionCambioEstado(oferta)}
                                                >
                                                    {esPublicada ? 'Despublicar' : 'Publicar'}
                                                </button>
                                            </div>
                                        </td>
                                    </tr>
                                );
                            })}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>

            {/* Modal de creación / edición de oferta */}
            {modalAbierto && (
                <div
                    role="dialog"
                    aria-modal="true"
                    aria-labelledby="titulo-modal-oferta"
                    className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 overflow-y-auto"
                >
                    <div className="my-8 w-full max-w-3xl rounded-2xl bg-white p-6 shadow-xl border border-slate-200 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-start justify-between gap-4 border-b border-slate-200 pb-4 mb-5">
                            <div>
                                <p className="eyebrow">
                                    {ofertaEditando ? `OFERTA #${ofertaEditando.id}` : 'NUEVA VACANTE'}
                                </p>
                                <h2 id="titulo-modal-oferta" className="text-xl font-bold text-slate-900">
                                    {ofertaEditando ? 'Editar oferta laboral' : 'Crear oferta laboral'}
                                </h2>
                            </div>
                            <button
                                type="button"
                                onClick={cerrarModalFormulario}
                                aria-label="Cerrar formulario"
                                className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"
                            >
                                <Icono nombre="cerrar" size={20} />
                            </button>
                        </div>

                        <form onSubmit={manejarGuardarOferta} noValidate className="space-y-4">
                            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                                <div className="field">
                                    <label htmlFor="oferta-cargo">1. Cargo *</label>
                                    <input
                                        id="oferta-cargo"
                                        type="text"
                                        list="lista-cargos-sugeridos"
                                        value={formulario.cargo}
                                        onChange={(e) => actualizarCampo('cargo', e.target.value)}
                                        placeholder="Ej: Analista de Control de Calidad"
                                        disabled={guardando}
                                    />
                                    <datalist id="lista-cargos-sugeridos">
                                        {CATALOGO_CARGOS.map((c) => (
                                            <option key={c.cargo} value={c.cargo} />
                                        ))}
                                    </datalist>
                                    {erroresForm.cargo && (
                                        <span role="alert" className="text-xs font-medium text-rose-600">
                      {erroresForm.cargo}
                    </span>
                                    )}
                                </div>

                                <div className="field">
                                    <label htmlFor="oferta-categoria">2. Categoría o familia *</label>
                                    <input
                                        id="oferta-categoria"
                                        type="text"
                                        list="lista-categorias-sugeridas"
                                        value={formulario.categoria}
                                        onChange={(e) => actualizarCampo('categoria', e.target.value)}
                                        placeholder="Ej: Operaciones Mar / Profesional A"
                                        disabled={guardando}
                                    />
                                    <datalist id="lista-categorias-sugeridas">
                                        {categoriasDisponibles.map((cat) => (
                                            <option key={cat} value={cat} />
                                        ))}
                                    </datalist>
                                    {erroresForm.categoria && (
                                        <span role="alert" className="text-xs font-medium text-rose-600">
                      {erroresForm.categoria}
                    </span>
                                    )}
                                </div>

                                <div className="field">
                                    <label htmlFor="oferta-ubicacion">3. Ubicación *</label>
                                    <input
                                        id="oferta-ubicacion"
                                        type="text"
                                        list="lista-ubicaciones-sugeridas"
                                        value={formulario.ubicacion}
                                        onChange={(e) => actualizarCampo('ubicacion', e.target.value)}
                                        placeholder="Ej: Puerto Montt, Región de Los Lagos"
                                        disabled={guardando}
                                    />
                                    <datalist id="lista-ubicaciones-sugeridas">
                                        {ubicacionesDisponibles.map((ub) => (
                                            <option key={ub} value={ub} />
                                        ))}
                                    </datalist>
                                    {erroresForm.ubicacion && (
                                        <span role="alert" className="text-xs font-medium text-rose-600">
                      {erroresForm.ubicacion}
                    </span>
                                    )}
                                </div>

                                <div className="field">
                                    <label htmlFor="oferta-modalidad">4. Modalidad *</label>
                                    <select
                                        id="oferta-modalidad"
                                        value={formulario.modalidad}
                                        onChange={(e) => actualizarCampo('modalidad', e.target.value)}
                                        disabled={guardando}
                                    >
                                        <option value="Presencial">Presencial</option>
                                        <option value="Híbrida">Híbrida</option>
                                        <option value="Remota">Remota</option>
                                    </select>
                                    {erroresForm.modalidad && (
                                        <span role="alert" className="text-xs font-medium text-rose-600">
                      {erroresForm.modalidad}
                    </span>
                                    )}
                                </div>

                                <div className="field">
                                    <label htmlFor="oferta-fecha">5. Fecha de publicación *</label>
                                    <input
                                        id="oferta-fecha"
                                        type="date"
                                        value={formulario.fechaPublicacion}
                                        onChange={(e) => actualizarCampo('fechaPublicacion', e.target.value)}
                                        disabled={guardando}
                                    />
                                    {erroresForm.fechaPublicacion && (
                                        <span role="alert" className="text-xs font-medium text-rose-600">
                      {erroresForm.fechaPublicacion}
                    </span>
                                    )}
                                </div>

                                <div className="field">
                                    <label htmlFor="oferta-cupos">6. Cantidad de cupos *</label>
                                    <input
                                        id="oferta-cupos"
                                        type="number"
                                        min="1"
                                        max="999"
                                        step="1"
                                        value={formulario.cupos}
                                        onChange={(e) => actualizarCampo('cupos', e.target.value)}
                                        disabled={guardando}
                                    />
                                    {erroresForm.cupos && (
                                        <span role="alert" className="text-xs font-medium text-rose-600">
                      {erroresForm.cupos}
                    </span>
                                    )}
                                </div>

                                <div className="field">
                                    <label htmlFor="oferta-sueldo">11. Sueldo o rango salarial *</label>
                                    <input
                                        id="oferta-sueldo"
                                        type="text"
                                        value={formulario.rangoSalarial}
                                        onChange={(e) => actualizarCampo('rangoSalarial', e.target.value)}
                                        placeholder="Ej: $1.600.000 - $1.950.000 CLP"
                                        disabled={guardando}
                                    />
                                    {erroresForm.rangoSalarial && (
                                        <span role="alert" className="text-xs font-medium text-rose-600">
                      {erroresForm.rangoSalarial}
                    </span>
                                    )}
                                </div>

                                {!ofertaEditando && (
                                    <div className="field">
                                        <label htmlFor="oferta-estado-inicial">Estado inicial</label>
                                        <select
                                            id="oferta-estado-inicial"
                                            value={formulario.estadoPublicacion}
                                            onChange={(e) => actualizarCampo('estadoPublicacion', e.target.value)}
                                            disabled={guardando}
                                        >
                                            <option value="PUBLICADA">Publicada (visible en portal)</option>
                                            <option value="DESPUBLICADA">Despublicada (oculta del portal)</option>
                                        </select>
                                    </div>
                                )}
                            </div>

                            <div className="field">
                                <label htmlFor="oferta-descripcion">7. Descripción *</label>
                                <textarea
                                    id="oferta-descripcion"
                                    rows={3}
                                    value={formulario.descripcion}
                                    onChange={(e) => actualizarCampo('descripcion', e.target.value)}
                                    placeholder="Describe el propósito general del cargo y el contexto del equipo..."
                                    disabled={guardando}
                                />
                                {erroresForm.descripcion && (
                                    <span role="alert" className="text-xs font-medium text-rose-600">
                    {erroresForm.descripcion}
                  </span>
                                )}
                            </div>

                            <div className="field">
                                <label htmlFor="oferta-funciones">8. Funciones principales *</label>
                                <textarea
                                    id="oferta-funciones"
                                    rows={3}
                                    value={formulario.funciones}
                                    onChange={(e) => actualizarCampo('funciones', e.target.value)}
                                    placeholder="Detalla las responsabilidades y tareas principales del puesto..."
                                    disabled={guardando}
                                />
                                {erroresForm.funciones && (
                                    <span role="alert" className="text-xs font-medium text-rose-600">
                    {erroresForm.funciones}
                  </span>
                                )}
                            </div>

                            <div className="field">
                                <label htmlFor="oferta-requisitos">9. Requisitos *</label>
                                <textarea
                                    id="oferta-requisitos"
                                    rows={3}
                                    value={formulario.requisitos}
                                    onChange={(e) => actualizarCampo('requisitos', e.target.value)}
                                    placeholder="Formación académica, años de experiencia, certificaciones y conocimientos..."
                                    disabled={guardando}
                                />
                                {erroresForm.requisitos && (
                                    <span role="alert" className="text-xs font-medium text-rose-600">
                    {erroresForm.requisitos}
                  </span>
                                )}
                            </div>

                            <div className="field">
                                <label htmlFor="oferta-beneficios">10. Beneficios *</label>
                                <textarea
                                    id="oferta-beneficios"
                                    rows={2}
                                    value={formulario.beneficios}
                                    onChange={(e) => actualizarCampo('beneficios', e.target.value)}
                                    placeholder="Seguros, bonos, traslado, alimentación, capacitación..."
                                    disabled={guardando}
                                />
                                {erroresForm.beneficios && (
                                    <span role="alert" className="text-xs font-medium text-rose-600">
                    {erroresForm.beneficios}
                  </span>
                                )}
                            </div>

                            <div className="flex items-center justify-end gap-3 border-t border-slate-200 pt-4">
                                <button
                                    type="button"
                                    className="btn btn-secondary"
                                    onClick={cerrarModalFormulario}
                                    disabled={guardando}
                                >
                                    Cancelar
                                </button>
                                <button
                                    type="submit"
                                    className="btn btn-primary"
                                    disabled={guardando}
                                >
                                    {guardando
                                        ? 'Guardando oferta...'
                                        : ofertaEditando
                                            ? 'Guardar cambios'
                                            : 'Registrar oferta'}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Modal de confirmación para publicar / despublicar */}
            {confirmacionEstado && (
                <div
                    role="dialog"
                    aria-modal="true"
                    aria-labelledby="titulo-confirmar-estado"
                    className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4"
                >
                    <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl border border-slate-200">
                        <h2 id="titulo-confirmar-estado" className="text-lg font-bold text-slate-900">
                            {confirmacionEstado.accion === 'publicar'
                                ? 'Confirmar publicación de oferta'
                                : 'Confirmar despublicación de oferta'}
                        </h2>
                        <p className="mt-2 text-sm text-slate-600">
                            {confirmacionEstado.accion === 'publicar'
                                ? `¿Deseas publicar la oferta "${confirmacionEstado.oferta.cargo}"? Quedará visible de inmediato en el portal público para recibir postulaciones.`
                                : `¿Deseas despublicar la oferta "${confirmacionEstado.oferta.cargo}"? Dejará de aparecer en el portal público, pero permanecerá almacenada en el sistema junto con sus postulaciones asociadas.`}
                        </p>
                        <div className="mt-5 flex justify-end gap-3">
                            <button
                                type="button"
                                className="btn btn-secondary"
                                onClick={() => setConfirmacionEstado(null)}
                                disabled={procesandoEstado}
                            >
                                Cancelar
                            </button>
                            <button
                                type="button"
                                className="btn btn-primary"
                                onClick={confirmarCambioEstado}
                                disabled={procesandoEstado}
                            >
                                {procesandoEstado
                                    ? 'Procesando...'
                                    : confirmacionEstado.accion === 'publicar'
                                        ? 'Confirmar publicación'
                                        : 'Confirmar despublicación'}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}