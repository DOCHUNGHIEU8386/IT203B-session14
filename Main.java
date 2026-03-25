import java.sql.*;
import java.util.Scanner;

public class Main {

    private static final String URL = "jdbc:mysql://localhost:3306/bank_db";
    private static final String USER = "root";
    private static final String PASS = "123456";

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.print("Nhap tai khoan gui: ");
        String sender = sc.nextLine();

        System.out.print("Nhap tai khoan nhan: ");
        String receiver = sc.nextLine();

        System.out.print("Nhap so tien chuyen: ");
        double amount = sc.nextDouble();

        Connection conn = null;

        try {
            conn = DriverManager.getConnection(URL, USER, PASS);

            conn.setAutoCommit(false);

            String checkSQL = "SELECT Balance FROM Accounts WHERE AccountId = ?";
            double senderBalance = 0;

            try (PreparedStatement ps = conn.prepareStatement(checkSQL)) {
                ps.setString(1, sender);
                ResultSet rs = ps.executeQuery();

                if (!rs.next()) {
                    throw new Exception("Tai khoan gui khong ton tai");
                }

                senderBalance = rs.getDouble("Balance");

                if (senderBalance < amount) {
                    throw new Exception("Khong du so du");
                }
            }

            String callSQL = "{CALL sp_UpdateBalance(?, ?)}";

            try (CallableStatement cs = conn.prepareCall(callSQL)) {

                cs.setString(1, sender);
                cs.setDouble(2, -amount);
                cs.execute();

                cs.setString(1, receiver);
                cs.setDouble(2, amount);
                cs.execute();
            }

            conn.commit();
            System.out.println("\nChuyen tien thanh cong");

            String resultSQL = "SELECT * FROM Accounts WHERE AccountId IN (?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(resultSQL)) {
                ps.setString(1, sender);
                ps.setString(2, receiver);

                ResultSet rs = ps.executeQuery();

                System.out.println("\nKet qua:");
                while (rs.next()) {
                    System.out.println(
                            rs.getString("AccountId") + " | " +
                                    rs.getString("FullName") + " | " +
                                    rs.getDouble("Balance")
                    );
                }
            }

        } catch (Exception e) {
            System.out.println("\nLoi: " + e.getMessage());

            if (conn != null) {
                try {
                    conn.rollback();
                    System.out.println("Da rollback");
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }

        } finally {
            try {
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        sc.close();
    }
}