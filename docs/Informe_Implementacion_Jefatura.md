# Informe técnico — Dashboard de Jefatura AquaChile

## Arquitectura incorporada

- **Frontend:** nueva página `DashboardJefatura`, servicio Axios específico, estilos responsive, filtros y visualizaciones integradas con el shell existente.
- **Backend:** controlador de consulta, DTO de salida, servicio de cálculo, endpoint de definición de plazos, asignación y endpoint para estado de citas integrado al calendario del Analista.
- **Persistencia:** nuevas columnas nullable para evaluador asignado, fecha límite y estado de cita. Se incluye migración SQL alternativa.
- **Autenticación:** reutiliza el login y JWT actuales; el rol se determina desde la cuenta almacenada. No se agregó selector ni registro público de JEFATURA.

## Rol y permisos

`JEFATURA` se crea mediante variables de entorno (`AQUACHILE_JEFATURA_*`) en `InicializadorUsuarios`, se almacena con BCrypt y debe usar correo `@aquachile.cl`. El registro público sigue limitado a los roles que permitía originalmente.

`SecurityConfig` restringe `/api/jefatura/**` con `hasRole("JEFATURA")`. La nueva pantalla es consulta y no incluye botones de edición. Las rutas de candidatos, documentos, solicitudes y evaluaciones no se conceden a JEFATURA. Los cambios de fecha límite y estado de citas quedan reservados a ANALISTA.

## Indicadores y reglas

| Indicador | Origen | Regla aplicada |
|---|---|---|
| Postulaciones | `Postulacion.fechaPostulacion` | Conteo de registros del período consultado. |
| Solicitudes pendientes | `SolicitudEvaluacion.estado` | Total actual en estado pendiente, sujeto a filtros de persona/estado, sin limitar por fecha de creación. |
| Entrevistas agendadas | `Candidato.fechaCita`, `horaCita`, `estadoCita` | Citas futuras con fecha y hora válidas, no canceladas. El modelo es una cita por candidato, no una tabla de reservas. |
| Procesos en curso | `SolicitudEvaluacion.estado` | Total actual en estado “En proceso”, sujeto a filtros de persona/estado, sin limitar por fecha de creación. |
| Evaluaciones finalizadas | Solicitud + `Evaluacion.resultado` | Solicitudes finalizadas dentro del período que tienen resultado no vacío. |

Los gráficos de distribución y la tabla principal se limitan al período y filtros. Carga por evaluador/responsable, alertas y situación de plazos representan la situación actual, aun cuando la solicitud se haya creado antes del período.

## Asignaciones y plazos

La solicitud ahora guarda `evaluador_asignado` separado de `profesional_responsable`. La asignación que llega desde el formulario se valida en el backend contra una cuenta `EVALUADOR` activa. El formulario de solicitud permite seleccionar un evaluador disponible y la pantalla **Gestión de plazos** permite completar asignaciones históricas.

`fecha_limite` es nullable. Una solicitud activa queda como:

- `ATRASADA` si el plazo es anterior a la fecha local `America/Santiago`.
- `PRÓXIMA A VENCER` si el plazo está entre hoy y los próximos tres días.
- `EN PLAZO` si supera ese umbral.
- `SIN PLAZO DEFINIDO` si no tiene fecha.

Las solicitudes finalizadas se identifican como `FINALIZADA`. No se inventan fechas para solicitudes históricas.

## Endpoints nuevos

| Método | Endpoint | Permiso |
|---|---|---|
| GET | `/api/jefatura/dashboard` | JEFATURA |
| PUT | `/api/solicitudes/{id}/plazo` | ANALISTA |
| PUT | `/api/solicitudes/{id}/asignacion` | ANALISTA |
| PUT | `/api/candidatos/{id}/cita/estado` | ANALISTA |

El endpoint de dashboard acepta `desde`, `hasta`, `evaluador`, `responsable` y `estado`. Valida fechas y devuelve agregados, gráficos, opciones de filtro, alertas y filas mínimas para la tabla. Se documenta mediante anotaciones OpenAPI existentes.

## Datos de demostración

`InicializadorDemoJefatura` es opt-in (`AQUACHILE_DEMO_DATA_ENABLED=true`) y solo carga si no existen candidatos, postulaciones ni solicitudes. Genera registros ficticios y no pone estadísticas estáticas en React. Puede crear un segundo evaluador con `AQUACHILE_DEMO_EVALUADOR_2_PASSWORD`.

## Pruebas agregadas

- Frontend: `DashboardJefatura.test.jsx` y actualización de `NuevaSolicitud.test.jsx` para comprobar asignación obligatoria de un evaluador disponible y los datos enviados.
- Backend: `JefaturaDashboardServiceTest` verifica conteos, citas futuras/canceladas, solicitudes sin plazo y pendientes antiguos; `JwtAutenticacionSeguridadTest` incorpora un caso de JEFATURA con consulta permitida y operaciones restringidas.
- El calendario permite cancelar/reactivar citas y actualiza su estado en la base de datos. También se actualiza el constructor de `SolicitudEvaluacionController` en `ControllersUnitTest`.

## Limitaciones y comprobaciones pendientes

- No se ejecutaron builds, suite completa ni reportes JaCoCo/Vitest en el entorno de preparación. No se declara un porcentaje de cobertura ni el cumplimiento del umbral EFT de 85% hasta ejecutarlo en el clon completo.
- Las entrevistas no tienen entidad de reserva independiente. El sistema solo puede contar citas individuales por candidato utilizando los campos ya existentes, con el nuevo estado de cita.
- Las consultas del dashboard se ejecutan en backend. Postulaciones se cuentan mediante consulta de repositorio; solicitudes y evaluaciones usan fetch join para evitar N+1; las entrevistas usan una proyección con solo fecha, hora y estado para no cargar datos personales. El servicio todavía recorre el conjunto de solicitudes/evaluaciones para construir agrupaciones y alertas; para volúmenes de producción elevados conviene reemplazar esas lecturas por agregaciones SQL/JPQL y paginación de tabla.
- Las capturas reales del manual deben obtenerse después de iniciar la app con una base de demostración.
