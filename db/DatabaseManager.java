package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private static final String DB_URL = "jdbc:sqlite:hotel.db";
    private static Connection connection;

    public static Connection getConnection() {
    try {
        Class.forName("org.sqlite.JDBC");  // load driver
        return DriverManager.getConnection(DB_URL);
    } catch (Exception e) {
        throw new RuntimeException("Connection failed: " + e.getMessage(), e);
    }
}

    public static void initialize() {
    try (Statement stmt = getConnection().createStatement()) {

        stmt.execute("""
            CREATE TABLE IF NOT EXISTS rooms (
                room_number INTEGER PRIMARY KEY,
                type        TEXT    NOT NULL,
                price       REAL    NOT NULL,
                is_booked   INTEGER NOT NULL DEFAULT 0
            )
        """);

        stmt.execute("""
            CREATE TABLE IF NOT EXISTS bookings (
                id            INTEGER PRIMARY KEY AUTOINCREMENT,
                room_number   INTEGER NOT NULL,
                customer_name TEXT    NOT NULL,
                check_in      TEXT    NOT NULL,
                FOREIGN KEY (room_number) REFERENCES rooms(room_number)
            )
        """);

        stmt.execute("""
            CREATE TABLE IF NOT EXISTS bills (
                bill_id        INTEGER PRIMARY KEY AUTOINCREMENT,
                guest_name     TEXT    NOT NULL,
                room_number    INTEGER NOT NULL,
                check_in       TEXT    NOT NULL,
                check_out      TEXT    NOT NULL,
                total_amount   REAL    NOT NULL,
                payment_status TEXT    NOT NULL DEFAULT 'UNPAID'
            )
        """);

    } catch (Exception e) {   // 👈 CHANGE HERE
        throw new RuntimeException("DB init failed: " + e.getMessage(), e);
    }
}
}