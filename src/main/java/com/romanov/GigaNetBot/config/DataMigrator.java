package com.romanov.GigaNetBot.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.sql.*;

//@Component
public class DataMigrator implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataMigrator.class);

    // H2 — источник
    private static final String H2_URL = "jdbc:h2:file:./data/giganetdb";
    private static final String H2_USER = "SA";
    private static final String H2_PASSWORD = "";

    // PostgreSQL — приёмник
    private static final String PG_URL = "jdbc:postgresql://localhost:5432/giganetdb";
    private static final String PG_USER = "postgres";
    private static final String PG_PASSWORD = "123";

    @Override
    public void run(String... args) throws Exception {
        logger.info("🔄 Начинаем миграцию данных из H2 в PostgreSQL...");

        try (Connection h2Conn = DriverManager.getConnection(H2_URL, H2_USER, H2_PASSWORD);
             Connection pgConn = DriverManager.getConnection(PG_URL, PG_USER, PG_PASSWORD)) {

            // ✅ НОВОЕ: очищаем таблицы перед миграцией
            clearPostgresTables(pgConn);

            // Мигрируем каждую таблицу
            migrateTable(h2Conn, pgConn, "employees",
                    "id", "name", "telegram_username");

            migrateTable(h2Conn, pgConn, "requests",
                    "id", "address", "phone_number", "sub_name", "rate",
                    "condition", "time_of_creation", "connected_at", "time_of_change", "cooperator_id");

            migrateTable(h2Conn, pgConn, "trips",
                    "id", "cost", "description", "date");

            migrateTable(h2Conn, pgConn, "trip_participants",
                    "trip_id", "employee_id");

            logger.info("✅ Миграция завершена успешно!");

        } catch (SQLException e) {
            logger.error("❌ Ошибка миграции: {}", e.getMessage());
            throw e;
        }
    }

    // ✅ НОВЫЙ МЕТОД: очистка таблиц PostgreSQL
    private void clearPostgresTables(Connection pgConn) throws SQLException {
        logger.info("🧹 Очищаем таблицы PostgreSQL перед миграцией...");

        String[] tables = {
                "trip_participants",
                "trips",
                "requests",
                "employees"
        };

        try (Statement stmt = pgConn.createStatement()) {
            for (String table : tables) {
                try {
                    stmt.execute("TRUNCATE TABLE " + table + " RESTART IDENTITY CASCADE");
                    logger.info("  🗑️ Таблица {} очищена", table);
                } catch (SQLException e) {
                    if (e.getMessage().contains("does not exist")) {
                        logger.warn("  ⚠️ Таблица {} не существует — пропускаем", table);
                    } else {
                        throw e;
                    }
                }
            }
        }
    }

    private void migrateTable(Connection source, Connection target,
                              String tableName, String... columns) throws SQLException {
        logger.info("📋 Миграция таблицы: {}", tableName);

        String columnsList = String.join(", ", columns);
        String placeholders = String.join(", ", java.util.Collections.nCopies(columns.length, "?"));

        String selectSql = "SELECT " + columnsList + " FROM " + tableName;
        String insertSql = "INSERT INTO " + tableName + " (" + columnsList + ") VALUES (" + placeholders + ")";

        try (Statement stmt = source.createStatement();
             ResultSet rs = stmt.executeQuery(selectSql);
             PreparedStatement ps = target.prepareStatement(insertSql)) {

            int count = 0;
            while (rs.next()) {
                for (int i = 0; i < columns.length; i++) {
                    Object value = rs.getObject(i + 1);

                    // Если поле time_of_change NULL — подставляем текущее время
                    if (columns[i].equals("time_of_change") && value == null) {
                        value = java.time.Instant.now();
                    }

                    ps.setObject(i + 1, value);
                }
                ps.addBatch();
                count++;
            }

            ps.executeBatch();
            logger.info("✅ Таблица {}: перенесено {} записей", tableName, count);

        } catch (SQLException e) {
            if (e.getMessage().contains("does not exist")) {
                logger.warn("⚠️ Таблица {} не существует в H2 — пропускаем", tableName);
            } else {
                throw e;
            }
        }
    }
}