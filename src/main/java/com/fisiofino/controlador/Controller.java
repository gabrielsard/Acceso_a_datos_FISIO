package com.fisiofino.controlador;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import javax.xml.parsers.ParserConfigurationException;

import org.xml.sax.SAXException;

import com.fisiofino.LectorXML;
import com.fisiofino.database.GestioPacients;
import com.fisiofino.model.MalaltiaPacient;
import com.fisiofino.model.Pacient;
import com.fisiofino.vista.MenuView;

public class Controller {

    private final MenuView vista;
    private final GestioPacients gestiopacients;

    public Controller(MenuView vista, GestioPacients gestiopacients) {
        this.vista = vista;
        this.gestiopacients = gestiopacients;
    }

    public void inicia() {
        vista.mostraBenvinguda();
        boolean sortir = false;

        while (!sortir) {
            vista.MenuOpcions();
            try {
                String opcio = vista.demanaOpcio();
                if (opcio == null) break;

                switch (opcio.toUpperCase()) {
                    case "1":
                        carregarXml();
                        break;
                    case "2":
                        consultarInfoPersonal();
                        break;
                    case "3":
                        consultarInfoMedica();
                        break;
                    case "4":
                        consultarTots();
                        break;
                    case "5":
                        modificarEstat();
                        break;
                    case "X": sortir = true;                break;
                    default:  vista.mostraError("Opció no vàlida");
                }
            } catch (IOException e) {
                vista.mostraError("Error de lectura: " + e.getMessage());
                sortir = true;
            } catch (Exception e) {
                vista.mostraError(e.toString());
            }
        }
        
        vista.mostraMissatge("Fins aviat!");
    }

    private void carregarXml() throws IOException, ParserConfigurationException, SAXException, SQLException {
        String ruta = vista.demana("Ruta del fitxer XML (Enter per defecte 'pacientes_bluebutton.xml'): ");
        if (ruta == null || ruta.isBlank()) {
            ruta = "pacientes_bluebutton.xml";
        }

        Path pathXml = Path.of(ruta);
        if (!Files.exists(pathXml)) {
            vista.mostraError("No s'ha trobat el fitxer: " + pathXml.toAbsolutePath());
            return;
        }

        List<Pacient> pacients = LectorXML.llegirPacients(pathXml);
        int nousPacients = 0;
        for (Pacient p : pacients) {
            if (p.getDni() != null && gestiopacients.findBydniNie(p.getDni()) == null) {
                gestiopacients.CreatePatient(p);
                nousPacients++;
            }
        }

        List<MalaltiaPacient> malalties = LectorXML.llegirMalalties(pathXml);
        int novesMalalties = 0;
        int nousDiagnostics = 0;
        for (MalaltiaPacient mp : malalties) {
            if (mp.getCode() != null && !gestiopacients.findMalaltia(mp.getCode())) {
                if (gestiopacients.CreateMalaltia(mp)) {
                    novesMalalties++;
                }
            }

            if (mp.getDniPacient() != null && mp.getCode() != null) {
                if (!gestiopacients.findMalaltiaPacient(mp.getDniPacient(), mp.getCode(), mp.getStatus())) {
                    if (gestiopacients.CreateMalaltiaPacient(mp)) {
                        nousDiagnostics++;
                    }
                }
            }
        }

        vista.mostraMissatge("Càrrega completada -> Pacients nous: " + nousPacients
                + ", Malalties noves: " + novesMalalties
                + ", Diagnòstics nous: " + nousDiagnostics);
    }

    private void consultarInfoPersonal() throws IOException, SQLException {
        String dni = vista.demana("Introdueix el DNI/NIE del pacient: ");
        if (dni == null || dni.isBlank()) {
            vista.mostraError("El DNI/NIE no pot estar buit.");
            return;
        }

        Pacient p = gestiopacients.findBydniNie(dni.toUpperCase());
        if (p == null) {
            vista.mostraMissatge("No s'ha trobat cap pacient amb DNI/NIE: " + dni);
        } else {
            vista.mostraPacient(p);
        }
    }

    private void consultarInfoMedica() throws IOException, SQLException {
        String dni = vista.demana("Introdueix el DNI/NIE del pacient: ");
        if (dni == null || dni.isBlank()) {
            vista.mostraError("El DNI/NIE no pot estar buit.");
            return;
        }

        Pacient p = gestiopacients.findBydniNie(dni.toUpperCase());
        if (p == null) {
            vista.mostraMissatge("No s'ha trobat cap pacient amb DNI/NIE: " + dni);
            return;
        }

        List<MalaltiaPacient> malalties = gestiopacients.findDiseaseBydniNie(dni.toUpperCase());
        if (malalties.isEmpty()) {
            vista.mostraMissatge("Aquest pacient no té malalties registrades.");
        } else {
            vista.mostraMalaltiesPacient(malalties);
        }
    }

    private void consultarTots() throws SQLException {
        List<Pacient> pacients = gestiopacients.findAllPacients();
        if (pacients.isEmpty()) {
            vista.mostraMissatge("No hi ha cap pacient registrat a la base de dades.");
        } else {
            vista.mostraPacients(pacients);
        }
    }

    private void modificarEstat() throws IOException, SQLException {
        String dni = vista.demana("Introdueix el DNI/NIE del pacient: ");
        if (dni == null || dni.isBlank()) {
            vista.mostraError("El DNI/NIE no pot estar buit.");
            return;
        }

        Pacient p = gestiopacients.findBydniNie(dni.toUpperCase());
        if (p == null) {
            vista.mostraError("No existeix cap pacient amb DNI/NIE: " + dni);
            return;
        }

        String snomedCode = vista.demana("Introdueix el codi SNOMED de la malaltia: ");
        String nouEstat = vista.demana("Introdueix el nou estat (ex. Activo, Controlado, Resuelto): ");

        if (snomedCode == null || snomedCode.isBlank() || nouEstat == null || nouEstat.isBlank()) {
            vista.mostraError("El codi SNOMED i el nou estat són obligatoris.");
            return;
        }

        boolean actualitzat = gestiopacients.updateStatus(p.getIdPatient(), snomedCode, nouEstat);
        if (actualitzat) {
            vista.mostraMissatge("Estat de la malaltia actualitzat correctament.");
        } else {
            vista.mostraError("No s'ha trobat aquesta malaltia associada al pacient.");
        }
    }

}