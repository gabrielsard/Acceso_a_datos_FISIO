Vídeo demostrativo:
https://drive.google.com/drive/u/0/folders/1Trsv3byDWJmbPqPj7qxD7QZP5cCqbYKk 

Propuesta de mejora del modelo relacional
Al desarrollar la aplicación y revisar cómo se guardan los datos en las tablas patient, disease y patient_disease respecto a la información que nos llega del fichero pacientes_bluebutton.xml, he detectado tres aspectos que se podrían mejorar en una próxima versión:

1. Separación de los tratamientos y medicaciones en una tabla propia
Problema actual: En la tabla patient_disease, el campo treatment guarda todas las medicaciones de una enfermedad juntas en un solo texto separadas por punto y coma (por ejemplo: Budesonida inhalada 200 mcg, Cada 12 h; Salbutamol inhalado 100 mcg, A demanda). Esto incumple la primera forma normal porque tenemos varios valores dentro de una misma columna.

Mejora propuesta: Crear una tabla treatment conectada con patient_disease mediante la clave foránea id_diagnosis. De esta manera cada medicamento, dosis, unidad y frecuencia tendría su propia fila, y se podría consultar o modificar un medicamento concreto sin tener que editar todo el texto.

2. Control de estados y duplicados directamente en PostgreSQL
Problema actual: Ahora mismo la comprobación para no duplicar una enfermedad con el mismo estado para un paciente la hacemos desde el código Java con el método findMalaltiaPacient, y la columna status acepta cualquier texto porque es un VARCHAR abierto.

Mejora propuesta: Añadir una restricción CHECK a la columna status para que solo permita los estados válidos (Activo, Controlado y Resuelto) y añadir una restricción UNIQUE sobre id_patient, snomed_code y status en patient_disease. Así la propia base de datos protege los datos aunque alguien haga inserciones directamente desde SQL.

3. Registro de fechas de modificación y otros datos del fichero XML
Problema actual: El fichero pacientes_bluebutton.xml sigue el formato clínico CDA Blue Button, pero en nuestra base de datos solo guardamos los datos personales básicos y los problemas de salud, sin registrar cuándo se realiza cada cambio de estado.

Mejora propuesta: Añadir un campo updated_at de tipo TIMESTAMP a la tabla patient_disease para saber en qué fecha un fisioterapeuta ha cambiado el estado de una enfermedad, y ampliar el esquema con una tabla de alergias para aprovechar más información clínica del historial del paciente.

Ejemplo de las sentencias SQL para aplicar estas mejoras
ALTER TABLE patient_disease
ADD COLUMN updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
ADD CONSTRAINT chk_status CHECK (status IN ('Activo', 'Controlado', 'Resuelto')),
ADD CONSTRAINT uq_patient_disease_status UNIQUE (id_patient, snomed_code, status);

CREATE TABLE IF NOT EXISTS treatment (
id_treatment SERIAL PRIMARY KEY,
id_diagnosis INTEGER NOT NULL REFERENCES patient_disease(id_diagnosis) ON DELETE CASCADE,
medication VARCHAR(150) NOT NULL,
dose_value VARCHAR(20),
dose_unit VARCHAR(20),
frequency VARCHAR(100)
);