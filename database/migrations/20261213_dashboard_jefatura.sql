-- Migración manual alternativa si el entorno utiliza spring.jpa.hibernate.ddl-auto=validate/none.
-- La configuración actual del proyecto usa ddl-auto=update, por lo que Hibernate crea estas columnas.

SET @schema_name = DATABASE();

SET @sql_evaluador = (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE solicitudes_evaluacion ADD COLUMN evaluador_asignado VARCHAR(100) NULL',
    'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'solicitudes_evaluacion'
    AND COLUMN_NAME = 'evaluador_asignado'
);
PREPARE stmt_evaluador FROM @sql_evaluador;
EXECUTE stmt_evaluador;
DEALLOCATE PREPARE stmt_evaluador;

SET @sql_plazo = (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE solicitudes_evaluacion ADD COLUMN fecha_limite DATE NULL',
    'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'solicitudes_evaluacion'
    AND COLUMN_NAME = 'fecha_limite'
);
PREPARE stmt_plazo FROM @sql_plazo;
EXECUTE stmt_plazo;
DEALLOCATE PREPARE stmt_plazo;

SET @sql_estado_cita = (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE candidatos ADD COLUMN estado_cita VARCHAR(20) NULL',
    'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'candidatos'
    AND COLUMN_NAME = 'estado_cita'
);
PREPARE stmt_estado_cita FROM @sql_estado_cita;
EXECUTE stmt_estado_cita;
DEALLOCATE PREPARE stmt_estado_cita;
