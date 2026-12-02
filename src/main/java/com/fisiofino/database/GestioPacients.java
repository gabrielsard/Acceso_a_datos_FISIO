package com.fisiofino.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.fisiofino.model.MalaltiaPacient;
import com.fisiofino.model.Pacient;

public class GestioPacients {

//Apartat 1: Insercions a partir del XML
    public int CreatePatient(Pacient p) throws SQLException {

        int idPacient = 0;

        Pacient existent = findBydniNie(p.getDni());
        if (existent != null) {
            return existent.getIdPatient();
        }

        String sql = """
                INSERT INTO patient (given_name, family_name, nif, birth_date, gender,
                                     address, city, postal_code, country, telephone, email)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql, new String[] { "id_patient" })) {

            ps.setString(1, p.getGivenName());
            ps.setString(2, p.getFamilyName());
            ps.setString(3, p.getDni());

            if (p.getBirthDate() != null) {
                ps.setObject(4, p.getBirthDate());
            } else {
                ps.setNull(4, Types.DATE);
            }

            setStringONull(ps, 5, p.getGender());
            setStringONull(ps, 6, p.getAddress());
            setStringONull(ps, 7, p.getCity());
            setStringONull(ps, 8, p.getPostalCode());
            setStringONull(ps, 9, p.getCountry());
            setStringONull(ps, 10, p.getTelephone());
            setStringONull(ps, 11, p.getEmail());

            ps.executeUpdate();

            try (ResultSet claus = ps.getGeneratedKeys()) {
                if (claus.next()) {
                    idPacient = claus.getInt(1);
                    p.setIdPatient(idPacient);
                }
            }
        }

        return idPacient;
    }

    public boolean CreateMalaltia(MalaltiaPacient mp) throws SQLException {

        boolean malaltiaCreada = false;

        if (findMalaltia(mp.getCode())) {
            return false;
        }

        String sql = "INSERT INTO disease (snomed_code, name_disease) VALUES (?, ?)";

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, mp.getCode());
            ps.setString(2, mp.getName());
            malaltiaCreada = ps.executeUpdate() > 0;
        }

        return malaltiaCreada;
    }

    public boolean CreateMalaltiaPacient(MalaltiaPacient mp) throws SQLException {

        boolean malaltiaPacientCreada = false;

        Pacient pacient = findBydniNie(mp.getDniPacient());
        if (pacient == null) {
            return false;
        }

        if (findMalaltiaPacient(mp.getDniPacient(), mp.getCode(), mp.getStatus())) {
            return false;
        }

        String sql = """
                INSERT INTO patient_disease (id_patient, snomed_code, status, treatment)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, pacient.getIdPatient());
            ps.setString(2, mp.getCode());
            ps.setString(3, mp.getStatus());
            setStringONull(ps, 4, mp.getTreatment());

            malaltiaPacientCreada = ps.executeUpdate() > 0;
        }

        return malaltiaPacientCreada;
    }

//Apartat 2: Cerca de pacient per DNI
    public Pacient findBydniNie(String dni_nie) throws SQLException {

        Pacient p = null;

        String sql = """
                SELECT id_patient, given_name, family_name, nif, birth_date, gender,
                       address, city, postal_code, country, telephone, email
                FROM patient
                WHERE nif = ?
                """;

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, dni_nie);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p = mapejarPacient(rs);
                }
            }
        }

        return p;
    }

//Apartat 3: Malalties del pacient
    public List<MalaltiaPacient> findDiseaseBydniNie(String dni_nie) throws SQLException {
        List<MalaltiaPacient> malaltiespacient = new ArrayList<MalaltiaPacient>();

        String sql = """
                SELECT p.nif, p.given_name, p.family_name,
                       d.snomed_code, d.name_disease, pd.status, pd.treatment
                FROM patient p
                JOIN patient_disease pd ON p.id_patient = pd.id_patient
                JOIN disease d ON pd.snomed_code = d.snomed_code
                WHERE p.nif = ?
                ORDER BY pd.id_diagnosis
                """;

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, dni_nie);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MalaltiaPacient mp = new MalaltiaPacient();
                    mp.setDniPacient(rs.getString("nif"));
                    mp.setGivenName(rs.getString("given_name"));
                    mp.setFamilyName(rs.getString("family_name"));
                    mp.setCode(rs.getString("snomed_code"));
                    mp.setName(rs.getString("name_disease"));
                    mp.setStatus(rs.getString("status"));
                    mp.setTreatment(rs.getString("treatment"));
                    malaltiespacient.add(mp);
                }
            }
        }

        return malaltiespacient;
    }

//Apartat 4: Llistar tots els pacients
    public List<Pacient> findAllPacients() throws SQLException {
        List<Pacient> pacients = new ArrayList<>();

        String sql = """
                SELECT id_patient, given_name, family_name, nif, birth_date, gender,
                       address, city, postal_code, country, telephone, email
                FROM patient
                ORDER BY id_patient
                """;

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                pacients.add(mapejarPacient(rs));
            }
        }

        return pacients;
    }

//Apartat 5: Modificar l'estat d'una malaltia d'un pacient
    public boolean updateStatus(int idPacient, String snomedCode, String status) throws SQLException {
        boolean modificat = false;

        String sql = "UPDATE patient_disease SET status = ? WHERE id_patient = ? AND snomed_code = ?";

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, idPacient);
            ps.setString(3, snomedCode);

            modificat = ps.executeUpdate() > 0;
        }

        return modificat;
    }

// funcions i mètodes accesoris i necessaris per saber si s'ha d'insertar o modificar
    public boolean findMalaltia(String SnomedCode) throws SQLException {
        boolean esMalaltia = false;

        String sql = "SELECT 1 FROM disease WHERE snomed_code = ?";

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, SnomedCode);

            try (ResultSet rs = ps.executeQuery()) {
                esMalaltia = rs.next();
            }
        }

        return esMalaltia;
    }

    public boolean findMalaltiaPacient(String dniPacient, String SnomedCode, String status) throws SQLException {
        boolean esMalaltiaPacient = false;

        String sql = """
                SELECT 1
                FROM patient_disease pd
                JOIN patient p ON pd.id_patient = p.id_patient
                WHERE p.nif = ? AND pd.snomed_code = ? AND pd.status = ?
                """;

        try (Connection con = Connexio.obtenirConnexio();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, dniPacient);
            ps.setString(2, SnomedCode);
            ps.setString(3, status);

            try (ResultSet rs = ps.executeQuery()) {
                esMalaltiaPacient = rs.next();
            }
        }

        return esMalaltiaPacient;
    }

    private Pacient mapejarPacient(ResultSet rs) throws SQLException {
        Pacient p = new Pacient();
        p.setIdPatient(rs.getInt("id_patient"));
        p.setGivenName(rs.getString("given_name"));
        p.setFamilyName(rs.getString("family_name"));
        p.setDni(rs.getString("nif"));
        p.setBirthDate(rs.getObject("birth_date", LocalDate.class));
        p.setGender(rs.getString("gender"));
        p.setAddress(rs.getString("address"));
        p.setCity(rs.getString("city"));
        p.setPostalCode(rs.getString("postal_code"));
        p.setCountry(rs.getString("country"));
        p.setTelephone(rs.getString("telephone"));
        p.setEmail(rs.getString("email"));
        return p;
    }

    private void setStringONull(PreparedStatement ps, int index, String valor) throws SQLException {
        if (valor == null || valor.isBlank()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, valor);
        }
    }

}