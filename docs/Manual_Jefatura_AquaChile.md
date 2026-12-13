# Manual de usuario — Dashboard de Jefatura

## Propósito

El Dashboard de Jefatura es un perfil de consulta para supervisar la gestión de postulaciones y solicitudes de evaluación psicolaboral. No habilita la edición de candidatos, solicitudes, evaluaciones, resultados ni observaciones.

## Ingreso

1. Inicia sesión desde la pantalla habitual del panel interno.
2. El backend identifica el rol de la cuenta. No existe selector de roles en el login.
3. Una cuenta con rol `JEFATURA` llega a `/jefatura`.
4. Si la sesión no tiene ese rol, la API devuelve `403` al consultar el endpoint del dashboard.

La cuenta se crea desde la configuración del backend con las variables `AQUACHILE_JEFATURA_USERNAME`, `AQUACHILE_JEFATURA_NAME`, `AQUACHILE_JEFATURA_EMAIL` y `AQUACHILE_JEFATURA_PASSWORD`. El correo debe terminar en `@aquachile.cl`. Las cuatro variables deben estar configuradas; si están vacías, no se crea la cuenta. La contraseña se almacena con BCrypt.

## Indicadores

- **Postulaciones:** registros de `postulaciones` cuya `fecha_postulacion` está dentro del período seleccionado.
- **Solicitudes pendientes:** solicitudes que actualmente están en estado `Pendiente` y coinciden con los filtros de responsable/evaluador, sin limitarse por fecha de creación.
- **Entrevistas agendadas:** citas futuras (fecha y hora posteriores al momento de consulta en `America/Santiago`) registradas en `candidatos.fecha_cita` y `candidatos.hora_cita`, excluyendo registros marcados `estado_cita = CANCELADA`.
- **Procesos en curso:** solicitudes que actualmente están en estado `En proceso` y coinciden con los filtros de responsable/evaluador, sin limitarse por fecha de creación.
- **Evaluaciones finalizadas:** solicitudes finalizadas del período que tienen un resultado de evaluación no vacío.

Postulaciones y entrevistas son indicadores operativos globales de sus respectivas fuentes y no se restringen por evaluador/responsable, porque las entidades actuales no guardan esas asignaciones. Las solicitudes sí responden a esos filtros.

## Filtros

El panel permite seleccionar últimos 7, 30 o 90 días, o un rango personalizado. También permite filtrar por evaluador, responsable y estado. Las opciones de evaluador se obtienen de las cuentas activas con rol `EVALUADOR`.

El período limita postulaciones, evaluaciones finalizadas, distribución por estado y tabla principal. Las tarjetas de pendientes y procesos en curso, la carga de trabajo y el bloque de plazos se calculan sobre el conjunto actual de solicitudes que coinciden con los filtros de persona/estado, sin excluir solicitudes antiguas por fecha de creación. Las entrevistas muestran citas futuras y tampoco dependen del período de creación.

## Carga de trabajo

El panel presenta dos agrupaciones distintas:

- **Evaluador:** nuevo campo `evaluador_asignado`, almacenado como username de la cuenta EVALUADOR.
- **Responsable:** campo existente `profesional_responsable`, conservado como dato independiente.

Los registros antiguos no reciben un evaluador inventado: se muestran como “Sin evaluador asignado” hasta que un Analista complete la asignación desde **Gestión de plazos**.

## Plazos

Una solicitud abierta se clasifica como:

- **Atrasada:** fecha límite anterior a la fecha local `America/Santiago`.
- **Próxima a vencer:** fecha límite entre hoy y los próximos tres días.
- **En plazo:** fecha límite posterior al umbral de próximos tres días.
- **Sin plazo definido:** `fecha_limite` está vacío.

Una solicitud finalizada se muestra como `Finalizada`. No se generan fechas límite automáticamente para solicitudes preexistentes.

El perfil Analista puede registrar una fecha límite al crear una solicitud y actualizarla desde **Gestión de plazos**. En esa misma pantalla puede corregir el responsable y asignar evaluadores a solicitudes históricas que quedaron sin asignación. Jefatura solo puede consultar.

## Privacidad y permisos

El endpoint `/api/jefatura/dashboard` entrega datos resumidos de seguimiento: identificador de solicitud, nombre del candidato, cargo, responsable, evaluador, estado y fechas. No devuelve correo, teléfono, currículum, informes psicolaborales ni observaciones. El backend restringe la ruta a `ROLE_JEFATURA`; el resto de endpoints conserva sus reglas de autorización existentes.

## Limitaciones conocidas del modelo actual

- Las entrevistas se registran en campos de fecha/hora dentro de `Candidato`, no en una tabla de reservas. El dashboard solo puede medir citas futuras con esos datos. Se agregó `estado_cita` y el endpoint `PUT /api/candidatos/{id}/cita/estado` para marcar `AGENDADA` o `CANCELADA`; el Analista puede cancelar/reactivar la cita desde el calendario. El endpoint requiere rol ANALISTA. No se incorporó una entidad independiente de reservas, por lo que no es posible distinguir más de una cita histórica por candidato.
- Los datos antiguos no contienen `evaluador_asignado` ni `fecha_limite`; quedan sin asignación/plazo hasta que un Analista complete la información.
- El dashboard no presenta datos de demostración por defecto. La carga ficticia es optativa mediante `AQUACHILE_DEMO_DATA_ENABLED=true` y solo se ejecuta si no existen solicitudes ni postulaciones, para evitar mezclar datos de prueba con datos existentes.
- Las capturas de pantalla deben generarse desde la aplicación ejecutándose con una base de datos disponible. Este paquete no incluye imágenes conceptuales como si fueran capturas reales.

## Capturas para completar el manual

Después de iniciar el proyecto con una cuenta JEFATURA y datos disponibles, incorporar capturas reales de:
1. Vista general y cinco KPI.
2. Distribución por estado y control de plazos.
3. Carga por evaluador y responsable.
4. Tabla de seguimiento y filtros.
