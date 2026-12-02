package com.fisiofino.database;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class Connexio {

    private static HikariDataSource dataSource = null;

    public static void iniciaConnexio(String connPropertiesPath) throws IOException {
        if (dataSource != null && !dataSource.isClosed()) {
            return;
        }

        Properties props = new Properties();
        Path rutaDirecta = Path.of(connPropertiesPath);
        Path rutaRecursos = Path.of("src", "main", "resources", connPropertiesPath);

        if (Files.exists(rutaDirecta)) {
            try (BufferedReader reader = Files.newBufferedReader(rutaDirecta, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        } else if (Files.exists(rutaRecursos)) {
            try (BufferedReader reader = Files.newBufferedReader(rutaRecursos, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        } else {
            try (InputStream is = Connexio.class.getClassLoader().getResourceAsStream(connPropertiesPath)) {
                if (is == null) {
                    throw new IOException("No s'ha trobat el fitxer: " + rutaDirecta.toAbsolutePath());
                }
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    props.load(reader);
                }
            }
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(props.getProperty("DB_URL").trim());
        config.setUsername(props.getProperty("DB_USER").trim());
        config.setPassword(props.getProperty("DB_PASSWORD").trim());

        int maxPool = Integer.parseInt(props.getProperty("DB_MAX_POOL", "4").trim());
        config.setMaximumPoolSize(maxPool);

        try {
            dataSource = new HikariDataSource(config);
        } catch (Exception e) {
            throw new IOException("Error connectant amb PostgreSQL: " + e.getMessage(), e);
        }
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