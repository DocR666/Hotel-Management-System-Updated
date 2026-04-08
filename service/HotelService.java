package service;

import db.DatabaseManager;
import model.Bill;
import model.Booking;
import model.Room;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class HotelService {

    public HotelService() {
        DatabaseManager.initialize();
    }

    // ── Rooms ─────────────────────────────────────────────────

    public void addRoom(Room room) {
        String sql = "INSERT INTO rooms(room_number, type, price, is_booked) VALUES (?,?,?,0)";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, room.getRoomNumber());
            ps.setString(2, room.getType());
            ps.setDouble(3, room.getPrice());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("addRoom failed: " + e.getMessage(), e);
        }
    }

    public void updateRoom(int roomNumber, String newType, double newPrice) {
        String sql = "UPDATE rooms SET type=?, price=? WHERE room_number=?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setString(1, newType);
            ps.setDouble(2, newPrice);
            ps.setInt(3, roomNumber);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("updateRoom failed: " + e.getMessage(), e);
        }
    }

    public boolean deleteRoom(int roomNumber) {
        // Don't allow deleting a booked room
        String check = "SELECT is_booked FROM rooms WHERE room_number=?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(check)) {
            ps.setInt(1, roomNumber);
            ResultSet rs = ps.executeQuery();
            if (rs.next() && rs.getInt("is_booked") == 1) return false;
        } catch (SQLException e) {
            throw new RuntimeException("deleteRoom check failed: " + e.getMessage(), e);
        }

        String sql = "DELETE FROM rooms WHERE room_number=?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, roomNumber);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            throw new RuntimeException("deleteRoom failed: " + e.getMessage(), e);
        }
    }

    public List<Room> getRooms() {
        List<Room> list = new ArrayList<>();
        String sql = "SELECT * FROM rooms";
        try (Statement stmt = DatabaseManager.getConnection().createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Room r = new Room(rs.getInt("room_number"),
                                  rs.getString("type"),
                                  rs.getDouble("price"));
                r.setBooked(rs.getInt("is_booked") == 1);
                list.add(r);
            }
        } catch (SQLException e) {
            throw new RuntimeException("getRooms failed: " + e.getMessage(), e);
        }
        return list;
    }

    public List<Room> getAvailableRooms() {
        return getRooms().stream().filter(r -> !r.isBooked()).toList();
    }

    // ── Bookings ──────────────────────────────────────────────

    public boolean bookRoom(int roomNumber, String customerName) {
        try {
            Connection conn = DatabaseManager.getConnection();

            String check = "SELECT is_booked FROM rooms WHERE room_number=?";
            try (PreparedStatement ps = conn.prepareStatement(check)) {
                ps.setInt(1, roomNumber);
                ResultSet rs = ps.executeQuery();
                if (!rs.next() || rs.getInt("is_booked") == 1) return false;
            }

            String update = "UPDATE rooms SET is_booked=1 WHERE room_number=?";
            try (PreparedStatement ps = conn.prepareStatement(update)) {
                ps.setInt(1, roomNumber);
                ps.executeUpdate();
            }

            String insert = "INSERT INTO bookings(room_number, customer_name, check_in) VALUES (?,?,?)";
            try (PreparedStatement ps = conn.prepareStatement(insert)) {
                ps.setInt(1, roomNumber);
                ps.setString(2, customerName);
                ps.setString(3, LocalDate.now().toString());
                ps.executeUpdate();
            }

            return true;
        } catch (SQLException e) {
            throw new RuntimeException("bookRoom failed: " + e.getMessage(), e);
        }
    }

    public boolean checkoutRoom(int roomNumber) {
        try {
            Connection conn = DatabaseManager.getConnection();

            String check = "SELECT is_booked FROM rooms WHERE room_number=?";
            try (PreparedStatement ps = conn.prepareStatement(check)) {
                ps.setInt(1, roomNumber);
                ResultSet rs = ps.executeQuery();
                if (!rs.next() || rs.getInt("is_booked") == 0) return false;
            }

            String update = "UPDATE rooms SET is_booked=0 WHERE room_number=?";
            try (PreparedStatement ps = conn.prepareStatement(update)) {
                ps.setInt(1, roomNumber);
                ps.executeUpdate();
            }

            String del = "DELETE FROM bookings WHERE room_number=?";
            try (PreparedStatement ps = conn.prepareStatement(del)) {
                ps.setInt(1, roomNumber);
                ps.executeUpdate();
            }

            return true;
        } catch (SQLException e) {
            throw new RuntimeException("checkoutRoom failed: " + e.getMessage(), e);
        }
    }

    public String getGuestName(int roomNumber) {
        String sql = "SELECT customer_name FROM bookings WHERE room_number=?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, roomNumber);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getString("customer_name") : "Unknown";
        } catch (SQLException e) {
            return "Unknown";
        }
    }

    public LocalDate getCheckInDate(int roomNumber) {
        String sql = "SELECT check_in FROM bookings WHERE room_number=?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, roomNumber);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? LocalDate.parse(rs.getString("check_in")) : LocalDate.now();
        } catch (SQLException e) {
            return LocalDate.now();
        }
    }

    // ── Billing ───────────────────────────────────────────────

    public Bill generateBill(int roomNumber, LocalDate checkOut) {
        try {
            Connection conn     = DatabaseManager.getConnection();
            String     guest    = getGuestName(roomNumber);
            LocalDate  checkIn  = getCheckInDate(roomNumber);

            double price = 0;
            String priceQuery = "SELECT price FROM rooms WHERE room_number=?";
            try (PreparedStatement ps = conn.prepareStatement(priceQuery)) {
                ps.setInt(1, roomNumber);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) price = rs.getDouble("price");
            }

            long   nights = java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
            if (nights < 1) nights = 1;
            double total  = price * nights;

            String insert = """
                INSERT INTO bills(guest_name, room_number, check_in, check_out,
                                  total_amount, payment_status)
                VALUES (?,?,?,?,?,'UNPAID')
            """;
            int billId;
            try (PreparedStatement ps = conn.prepareStatement(insert,
                                            Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, guest);
                ps.setInt(2, roomNumber);
                ps.setString(3, checkIn.toString());
                ps.setString(4, checkOut.toString());
                ps.setDouble(5, total);
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                billId = keys.next() ? keys.getInt(1) : -1;
            }

            return new Bill(billId, guest, roomNumber, checkIn, checkOut, total, "UNPAID");

        } catch (SQLException e) {
            throw new RuntimeException("generateBill failed: " + e.getMessage(), e);
        }
    }

    public void markAsPaid(int billId) {
        String sql = "UPDATE bills SET payment_status='PAID' WHERE bill_id=?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, billId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("markAsPaid failed: " + e.getMessage(), e);
        }
    }

    public List<Bill> getBills() {
        List<Bill> list = new ArrayList<>();
        String sql = "SELECT * FROM bills ORDER BY bill_id DESC";
        try (Statement stmt = DatabaseManager.getConnection().createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Bill(
                    rs.getInt("bill_id"),
                    rs.getString("guest_name"),
                    rs.getInt("room_number"),
                    LocalDate.parse(rs.getString("check_in")),
                    LocalDate.parse(rs.getString("check_out")),
                    rs.getDouble("total_amount"),
                    rs.getString("payment_status")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("getBills failed: " + e.getMessage(), e);
        }
        return list;
    }
}