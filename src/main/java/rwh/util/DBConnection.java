package rwh.util;

import rwh.exception.DataAccessException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Central place for opening SQLite connections and creating the schema. */
public final class DBConnection {
    private static final String URL = "jdbc:sqlite:rwh.db";

    private DBConnection() { }

    public static Connection get() throws SQLException {
        Connection c = DriverManager.getConnection(URL);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");   // needed for ON DELETE CASCADE
        }
        return c;
    }

    /** Creates all tables if they do not exist yet. */
    public static void init() {
        String[] ddl = {
            "CREATE TABLE IF NOT EXISTS building (" +
            " id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL," +
            " roof_area REAL NOT NULL, roof_type TEXT NOT NULL)",

            "CREATE TABLE IF NOT EXISTS tank (" +
            " id INTEGER PRIMARY KEY AUTOINCREMENT," +
            " building_id INTEGER NOT NULL UNIQUE REFERENCES building(id) ON DELETE CASCADE," +
            " capacity REAL NOT NULL, current_level REAL NOT NULL DEFAULT 0)",

            "CREATE TABLE IF NOT EXISTS rainfall (" +
            " id INTEGER PRIMARY KEY AUTOINCREMENT," +
            " building_id INTEGER NOT NULL REFERENCES building(id) ON DELETE CASCADE," +
            " rain_date TEXT NOT NULL, rainfall_mm REAL NOT NULL)",

            "CREATE TABLE IF NOT EXISTS usage_log (" +
            " id INTEGER PRIMARY KEY AUTOINCREMENT," +
            " building_id INTEGER NOT NULL REFERENCES building(id) ON DELETE CASCADE," +
            " use_date TEXT NOT NULL, litres REAL NOT NULL, purpose TEXT)",

            "CREATE TABLE IF NOT EXISTS harvest_log (" +
            " id INTEGER PRIMARY KEY AUTOINCREMENT," +
            " building_id INTEGER NOT NULL REFERENCES building(id) ON DELETE CASCADE," +
            " log_date TEXT NOT NULL, harvested REAL NOT NULL, stored REAL NOT NULL, overflow REAL NOT NULL)"
        };
        try (Connection c = get(); Statement s = c.createStatement()) {
            for (String sql : ddl) s.execute(sql);
        } catch (SQLException e) {
            throw new DataAccessException("Could not initialise the database", e);
        }
    }
}
