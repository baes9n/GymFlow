-- GymFlow Etapa 17 / correccion posterior a V8.
-- La migracion V8 creo comida_plan.dia como SMALLINT, pero ComidaPlan.java
-- utiliza el tipo primitivo int y Hibernate 7 espera INTEGER.
-- Conserva los valores existentes, indices y la restriccion CHECK (1..7).
-- No modificar la V8 ni la tabla flyway_schema_history.
ALTER TABLE comida_plan
    ALTER COLUMN dia TYPE INTEGER USING dia::INTEGER;
