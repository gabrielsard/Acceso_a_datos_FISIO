## Vídeo demostratiu



---

## Proposta de millora del model relacional (Apartat complementari)

En desenvolupar l'aplicació i analitzar l'estructura de la base de dades (`patient`, `disease` i `patient_disease`) respecte a les dades que ens arriben del fitxer `pacientes_bluebutton.xml`, he detectat diverses limitacions que es podrien millorar en una versió futura del sistema:

### 1. Normalització dels tractaments i medicacions (relació 1:N)
* **Situació actual:** A la taula `patient_disease`, el camp `treatment` és de tipus `TEXT` i guarda totes les medicacions d'una malaltia juntes separades per punt i coma (per exemple, al cas de l'asma: `"Budesonida inhalada 200 mcg, Cada 12 h; Salbutamol inhalado 100 mcg, A demanda"`). Això trenca la primera forma normal (1FN) perquè s'estan emmagatzemant diversos valors en una mateixa columna.
* **Millora proposada:** Separar els tractaments en una nova taula `treatment` relacionada amb `patient_disease` mitjançant la clau forana `id_diagnosis`. D'aquesta manera, cada medicació (`medication`), dosi (`dose` i `unit`) i freqüència (`frequency`) tindria la seva pròpia fila, permetent filtrar pacients per medicament o modificar una dosi sense haver de reescriure tota la cadena de text.

### 2. Control d'estats i duplicats directament des de PostgreSQL
* **Situació actual:** Actualment, el control per no repetir la mateixa malaltia amb el mateix estat a un pacient es fa des de Java amb el mètode `findMalaltiaPacient(...)`, i la columna `status` és un `VARCHAR(50)` obert on es podria escriure qualsevol text per error.
* **Millora proposada:** Afegir una restricció `CHECK` a la columna `status` perquè només accepti els valors vàlids del sistema (`'Activo'`, `'Controlado'`, `'Resuelto'`) i definir una restricció `UNIQUE (id_patient, snomed_code, status)` a `patient_disease` perquè sigui la mateixa base de dades qui garanteixi la integritat de les dades encara que s'insereixin registres des de fora de l'aplicació Java.

### 3. Gestió d'al·lèrgies i dades clíniques del XML que ara es descarten
* **Situació actual:** El fitxer `pacientes_bluebutton.xml` segueix l'estàndard clínic CDA / Blue Button, però la nostra base de dades només recull les dades bàsiques de filiació i la llista de problemes (`<problem>`).
* **Millora proposada:** Ampliar l'esquema relacional amb una taula `allergy` (i la seva taula intermèdia `patient_allergy`) i afegir camps d'auditoria a `patient_disease` com `updated_at TIMESTAMP` per saber en quina data i hora un fisioterapeuta ha canviat l'estat d'una patologia de `'Activo'` a `'Resuelto'`.

### Proposta de DDL amb les millores aplicades

**sql**
ALTER TABLE patient_disease
    ADD COLUMN updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ADD CONSTRAINT chk_status CHECK (status IN ('Activo', 'Controlado', 'Resuelto')),
    ADD CONSTRAINT uq_patient_disease_status UNIQUE (id_patient, snomed_code, status);

CREATE TABLE IF NOT EXISTS treatment (
    id_treatment SERIAL PRIMARY KEY,
    id_diagnosis INTEGER      NOT NULL REFERENCES patient_disease(id_diagnosis) ON DELETE CASCADE,
    medication   VARCHAR(150) NOT NULL,
    dose_value   VARCHAR(20),
    dose_unit    VARCHAR(20),
    frequency    VARCHAR(100)
);