package com.cml.dbskills;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.List;
import java.util.Map;

public class Main {

    public static void main(String[] args) throws Exception {
        var users = readInput(args);

        var host = getenv("PGHOST", "localhost");
        var port = getenv("PGPORT", "5432");
        var db   = getenv("PGDATABASE", "postgres");
        var user = getenv("PGUSER", "postgres");
        var pass = getenv("PGPASSWORD", "password");

        //var url = STR."jdbc:postgresql://\{host}:\{port}/\{db}?sslmode=disable";
        var url = String.format("jdbc:postgresql://%s:%s/%s?sslmode=disable", host, port, db);

        var sql = """
            INSERT INTO app.users (email, display_name)
            VALUES (?, ?)
            ON CONFLICT (email)
              DO UPDATE SET display_name = EXCLUDED.display_name
            RETURNING id, email, display_name, created_at
            """;

        try (var conn = DriverManager.getConnection(url, user, pass)) {
            conn.setAutoCommit(false);
            try (var ps = conn.prepareStatement(sql)) {
                for (var row : users) {
                    var email = row.get("email");
                    var displayName = row.get("display_name");
                    if (email == null || displayName == null) continue;

                    ps.setString(1, email.toString());
                    ps.setString(2, displayName.toString());

                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) {
                            System.out.printf(
                                "Insert/Updated id=%d email=%s name=%s created_at=%s%n",
                                rs.getLong("id"),
                                rs.getString("email"),
                                rs.getString("display_name"),
                                rs.getTimestamp("created_at")
                            );
                        }
                    }
                }
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private static List<Map<String, Object>> readInput(String[] args) throws Exception {
        var mapper = new ObjectMapper();
        if (args.length == 1 && Files.exists(Path.of(args[0]))) {
            return mapper.readValue(new File(args[0]), new TypeReference<>() {});
        }
        var inline = """
            [
              {"email":"ada@example.com","display_name":"Ada Lovelace"},
              {"email":"grace@example.com","display_name":"Grace Hopper"}
            ]
            """;
        return mapper.readValue(inline, new TypeReference<>() {});
    }

    private static String getenv(String key, String def) {
        return System.getenv().getOrDefault(key, def);
    }
}
