package com.fisiofino.database;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**** AQUESTA CLASSE DEFINEIX LA CONNEXIÓ I EL DATASOURCE */

public class Connexio {

    private static HikariDataSource dataSource = null;

    /**
     * Inicia el pool de connexions amb el fitxer de configuració EXTERN (fora del jar).
     *
     * @param connPropertiesPath ruta del fitxer conn.properties (absoluta o relativa al directori de
     *                           treball). Conté DB_URL, DB_USER, DB_PASSWORD i DB_MAX_POOL; com que
     *                           inclou la contrasenya, no s'ha de pujar al repositori.
     */
    public static void iniciaConnexio(String connPropertiesPath) throws IOException {
        if (dataSource != null && !dataSource.isClosed()) {
            return;
        }

        Properties props = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(Path.of(connPropertiesPath))) {
            props.load(reader);
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(props.getProperty("DB_URL"));
        config.setUsername(props.getProperty("DB_USER"));
        config.setPassword(props.getProperty("DB_PASSWORD"));

        int maxPool = Integer.parseInt(props.getProperty("DB_MAX_POOL", "4"));
        config.setMaximumPoolSize(maxPool);

        dataSource = new HikariDataSource(config);
    }

    public static Connection obtenirConnexio() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            throw new IllegalStateException("El pool de connexions no està inicialitzat.");
        }
        return dataSource.getConnection();
    }

    public static void tancaConnexio() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            dataSource = null;
        }
    }

}