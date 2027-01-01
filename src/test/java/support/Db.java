package support;

import config.ConfigReader;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** The API always stamps a sale with "now", so date tests set sold_at directly. */
public final class Db {

    private Db() {
    }

    public static void setSoldAt(int saleId, String utcTime) {
        try (Connection db = DriverManager.getConnection(ConfigReader.get("db.url"),
                ConfigReader.get("db.username"), ConfigReader.get("db.password"));
             PreparedStatement sql = db.prepareStatement("UPDATE sales SET sold_at = ? WHERE id = ?")) {
            sql.setString(1, utcTime);
            sql.setInt(2, saleId);
            sql.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not set sold_at for sale " + saleId, e);
        }
    }

    /** Gives a purchase to another Client without needing that Client's login. */
    public static void setCustomer(int saleId, int clientId) {
        try (Connection db = DriverManager.getConnection(ConfigReader.get("db.url"),
                ConfigReader.get("db.username"), ConfigReader.get("db.password"));
             PreparedStatement sql = db.prepareStatement("UPDATE sales SET customer_id = ? WHERE id = ?")) {
            sql.setInt(1, clientId);
            sql.setInt(2, saleId);
            sql.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not set the customer of sale " + saleId, e);
        }
    }
}
