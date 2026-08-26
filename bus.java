import java.sql.*;
import java.util.*;

public class bus{

    static Scanner s = new Scanner(System.in);

    static final String URL = "jdbc:mysql://localhost:3306/pv";
    static final String USER = "root";
    static final String PASSWORD = "mounith@2006";

    public static void main(String[] args) {

        while (true) {

            System.out.println();
            System.out.println("==========================================");
            System.out.println("            BUS BOOKING SYSTEM");
            System.out.println("==========================================");
            System.out.print("Enter Source      : ");
            String source = s.nextLine().trim();

            System.out.print("Enter Destination : ");
            String destination = s.nextLine().trim();

            if (source.isEmpty() || destination.isEmpty()) {
                System.out.println("Source and destination cannot be empty.");
                continue;
            }

            ArrayList<Integer> busIds =
                    showAvailableBuses(source, destination);

            if (busIds.isEmpty()) {

                System.out.println();
                System.out.println(
                        "No buses available from " +
                        source +
                        " to " +
                        destination
                );

                System.out.print(
                        "\nDo you want to search another route? (Yes/No): "
                );

                String answer = s.nextLine();

                if (!answer.equalsIgnoreCase("Yes")) {
                    System.out.println("Thank you.");
                    break;
                }

                continue;
            }

            int selectedBusId =
                    chooseBus(busIds);

            if (selectedBusId == -1) {
                continue;
            }

            boolean continueBusMenu =
                    busMenu(
                            selectedBusId,
                            source,
                            destination
                    );

            if (!continueBusMenu) {
                break;
            }
        }

        s.close();
    }

    public static ArrayList<Integer> showAvailableBuses(
            String source,
            String destination
    ) {

        ArrayList<Integer> busIds =
                new ArrayList<>();

        String query =
                "SELECT b.bus_id, " +
                "b.bus_name, " +
                "b.bus_type, " +
                "COUNT(CASE WHEN s.status = 0 THEN 1 END) AS available_seats " +
                "FROM buses b " +
                "JOIN routes r ON b.route_id = r.route_id " +
                "LEFT JOIN seats s ON b.bus_id = s.bus_id " +
                "WHERE LOWER(r.source) = LOWER(?) " +
                "AND LOWER(r.destination) = LOWER(?) " +
                "GROUP BY b.bus_id, b.bus_name, b.bus_type " +
                "ORDER BY b.bus_id";

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        );

                PreparedStatement ps =
                        conn.prepareStatement(query)
        ) {

            ps.setString(1, source);
            ps.setString(2, destination);

            ResultSet rs =
                    ps.executeQuery();

            int count = 1;

            System.out.println();
            System.out.println("==========================================");
            System.out.println("             BUSES AVAILABLE");
            System.out.println("==========================================");
            System.out.println(
                    "Route : " +
                    source +
                    " -> " +
                    destination
            );
            System.out.println("==========================================");

            while (rs.next()) {

                int busId =
                        rs.getInt("bus_id");

                String busName =
                        rs.getString("bus_name");

                String busType =
                        rs.getString("bus_type");

                int availableSeats =
                        rs.getInt("available_seats");

                busIds.add(busId);

                System.out.println(
                        count +
                        ". " +
                        busName
                );

                System.out.println(
                        "   Type             : " +
                        busType
                );

                System.out.println(
                        "   Available Seats  : " +
                        availableSeats
                );

                System.out.println(
                        "------------------------------------------"
                );

                count++;
            }

            System.out.println("==========================================");

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }

        return busIds;
    }

    public static int chooseBus(
            ArrayList<Integer> busIds
    ) {

        while (true) {

            System.out.print(
                    "Choose Bus: "
            );

            try {

                int choice =
                        Integer.parseInt(
                                s.nextLine().trim()
                        );

                if (choice >= 1 &&
                        choice <= busIds.size()) {

                    return busIds.get(choice - 1);
                }

                System.out.println(
                        "Invalid bus choice."
                );

            } catch (Exception e) {

                System.out.println(
                        "Please enter a valid number."
                );
            }
        }
    }

    public static boolean busMenu(
            int busId,
            String source,
            String destination
    ) {

        while (true) {

            String busName =
                    getBusName(busId);

            String busType =
                    getBusType(busId);

            System.out.println();
            System.out.println("==========================================");
            System.out.println("              SELECTED BUS");
            System.out.println("==========================================");
            System.out.println(
                    "Bus         : " +
                    busName
            );
            System.out.println(
                    "Bus Type    : " +
                    busType
            );
            System.out.println(
                    "Route       : " +
                    source +
                    " -> " +
                    destination
            );
            System.out.println("==========================================");
            System.out.println("1 - View Available Seats");
            System.out.println("2 - Book Ticket");
            System.out.println("3 - View Booking using PNR");
            System.out.println("4 - Cancel Booking using PNR");
            System.out.println("5 - Change Bus");
            System.out.println("6 - Exit");
            System.out.println("==========================================");

            System.out.print(
                    "Enter choice: "
            );

            String input =
                    s.nextLine().trim();

            int choice;

            try {

                choice =
                        Integer.parseInt(input);

            } catch (Exception e) {

                System.out.println(
                        "Please enter a valid number."
                );

                continue;
            }

            switch (choice) {

                case 1:

                    showSeatsForBooking(
                            busId
                    );

                    break;

                case 2:

                    bookTicket(
                            busId,
                            source,
                            destination
                    );

                    break;

                case 3:

                    viewBookingByPNR();

                    break;

                case 4:

                    cancelBookingByPNR();

                    break;

                case 5:

                    return true;

                case 6:

                    System.out.println(
                            "Thank you for using Bus Booking System."
                    );

                    return false;

                default:

                    System.out.println(
                            "Invalid choice."
                    );
            }
        }
    }

    public static void bookTicket(
            int busId,
            String source,
            String destination
    ) {

        String busName =
                getBusName(busId);

        String busType =
                getBusType(busId);

        System.out.println();
        System.out.println("==========================================");
        System.out.println("             BOOK TICKET");
        System.out.println("==========================================");
        System.out.println(
                "Bus         : " +
                busName
        );
        System.out.println(
                "Bus Type    : " +
                busType
        );
        System.out.println(
                "Route       : " +
                source +
                " -> " +
                destination
        );
        System.out.println("==========================================");

        showSeatsForBooking(busId);

        int availableSeats =
                getAvailableSeatCount(busId);

        if (availableSeats == 0) {

            System.out.println(
                    "No seats are available in this bus."
            );

            return;
        }

        System.out.print(
                "How many seats do you want to book? "
        );

        int numberOfSeats;

        try {

            numberOfSeats =
                    Integer.parseInt(
                            s.nextLine().trim()
                    );

        } catch (Exception e) {

            System.out.println(
                    "Invalid number of seats."
            );

            return;
        }

        if (numberOfSeats <= 0) {

            System.out.println(
                    "Number of seats must be greater than 0."
            );

            return;
        }

        if (numberOfSeats > availableSeats) {

            System.out.println(
                    "Only " +
                    availableSeats +
                    " seats are available."
            );

            return;
        }

        ArrayList<Integer> selectedSeatIds =
                new ArrayList<>();

        ArrayList<String> selectedSeatLabels =
                new ArrayList<>();

        while (
                selectedSeatIds.size()
                        <
                numberOfSeats
        ) {

            System.out.print(
                    "Choose Seat " +
                    (selectedSeatIds.size() + 1) +
                    " : "
            );

            String seatLabel =
                    s.nextLine()
                            .trim()
                            .toUpperCase();

            if (seatLabel.isEmpty()) {

                System.out.println(
                        "Seat cannot be empty."
                );

                continue;
            }

            Integer seatId =
                    getAvailableSeatId(
                            busId,
                            seatLabel
                    );

            if (seatId == null) {

                System.out.println(
                        "Seat " +
                        seatLabel +
                        " is not available."
                );

                continue;
            }

            if (selectedSeatIds.contains(seatId)) {

                System.out.println(
                        "You already selected seat " +
                        seatLabel
                );

                continue;
            }

            selectedSeatIds.add(seatId);
            selectedSeatLabels.add(seatLabel);

            System.out.println(
                    "Seat " +
                    seatLabel +
                    " selected."
            );
        }

        System.out.println();
        System.out.println("==========================================");
        System.out.println("            SELECTED SEATS");
        System.out.println("==========================================");

        for (String seat :
                selectedSeatLabels) {

            System.out.println(
                    "Seat : " +
                    seat
            );
        }

        System.out.println("==========================================");

        ArrayList<String> names =
                new ArrayList<>();

        ArrayList<String> emails =
                new ArrayList<>();

        ArrayList<String> phones =
                new ArrayList<>();

        ArrayList<String> genders =
                new ArrayList<>();

        for (int i = 0;
             i < numberOfSeats;
             i++) {

            System.out.println();
            System.out.println(
                    "========== PASSENGER " +
                    (i + 1) +
                    " =========="
            );

            System.out.println(
                    "Seat : " +
                    selectedSeatLabels.get(i)
            );

            System.out.print("Name   : ");

            String name =
                    s.nextLine().trim();

            System.out.print("Email  : ");

            String email =
                    s.nextLine().trim();

            System.out.print("Phone  : ");

            String phone =
                    s.nextLine().trim();

            System.out.print("Gender : ");

            String gender =
                    s.nextLine().trim();

            if (
                    name.isEmpty() ||
                    email.isEmpty() ||
                    phone.isEmpty() ||
                    gender.isEmpty()
            ) {

                System.out.println(
                        "Passenger details cannot be empty."
                );

                i--;
                continue;
            }

            names.add(name);
            emails.add(email);
            phones.add(phone);
            genders.add(gender);
        }

        System.out.println();
        System.out.println("==========================================");
        System.out.println("             BOOKING SUMMARY");
        System.out.println("==========================================");
        System.out.println(
                "Source      : " +
                source
        );
        System.out.println(
                "Destination : " +
                destination
        );
        System.out.println(
                "Bus         : " +
                busName
        );
        System.out.println(
                "Bus Type    : " +
                busType
        );
        System.out.println(
                "Seats       : " +
                selectedSeatLabels
        );
        System.out.println(
                "Passengers  : " +
                numberOfSeats
        );
        System.out.println("==========================================");

        System.out.print(
                "Confirm Booking? (Yes/No): "
        );

        String confirmation =
                s.nextLine().trim();

        if (!confirmation.equalsIgnoreCase("Yes")) {

            System.out.println(
                    "Booking cancelled by user."
            );

            return;
        }

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        )
        ) {

            conn.setAutoCommit(false);

            try {

                int pnr =
                        generateUniquePNR(conn);

                String bookingQuery =
                        "INSERT INTO bookings " +
                        "(pnr, bus_id, source, destination) " +
                        "VALUES (?, ?, ?, ?)";

                int bookingId;

                try (
                        PreparedStatement bookingPs =
                                conn.prepareStatement(
                                        bookingQuery,
                                        Statement.RETURN_GENERATED_KEYS
                                )
                ) {

                    bookingPs.setInt(
                            1,
                            pnr
                    );

                    bookingPs.setInt(
                            2,
                            busId
                    );

                    bookingPs.setString(
                            3,
                            source
                    );

                    bookingPs.setString(
                            4,
                            destination
                    );

                    bookingPs.executeUpdate();

                    ResultSet keys =
                            bookingPs.getGeneratedKeys();

                    if (!keys.next()) {

                        throw new SQLException(
                                "Booking could not be created."
                        );
                    }

                    bookingId = 
                            keys.getInt(1);
                }

                String seatUpdateQuery =
                        "UPDATE seats " +
                        "SET status = 1 " +
                        "WHERE seat_id = ? " +
                        "AND status = 0";

                String passengerQuery =
                        "INSERT INTO booking_passengers " +
                        "(booking_id, seat_id, name, email, phone_no, gender) " +
                        "VALUES (?, ?, ?, ?, ?, ?)";

                for (int i = 0;
                     i < selectedSeatIds.size();
                     i++) {

                    int seatId =
                            selectedSeatIds.get(i);

                    String seatLabel =
                            selectedSeatLabels.get(i);

                    try (
                            PreparedStatement seatPs =
                                    conn.prepareStatement(
                                            seatUpdateQuery
                                    )
                    ) {

                        seatPs.setInt(
                                1,
                                seatId
                        );

                        int updated =
                                seatPs.executeUpdate();

                        if (updated == 0) {

                            throw new SQLException(
                                    "Seat " +
                                    seatLabel +
                                    " is no longer available."
                            );
                        }
                    }

                    try (
                            PreparedStatement passengerPs =
                                    conn.prepareStatement(
                                            passengerQuery
                                    )
                    ) {

                        passengerPs.setInt(
                                1,
                                bookingId
                        );

                        passengerPs.setInt(
                                2,
                                seatId
                        );

                        passengerPs.setString(
                                3,
                                names.get(i)
                        );

                        passengerPs.setString(
                                4,
                                emails.get(i)
                        );

                        passengerPs.setString(
                                5,
                                phones.get(i)
                        );

                        passengerPs.setString(
                                6,
                                genders.get(i)
                        );

                        passengerPs.executeUpdate();
                    }
                }

                conn.commit();

                System.out.println();
                System.out.println("==========================================");
                System.out.println("          BOOKING SUCCESSFUL");
                System.out.println("==========================================");
                System.out.println(
                        "PNR         : " +
                        pnr
                );
                System.out.println(
                        "Bus         : " +
                        busName
                );
                System.out.println(
                        "Route       : " +
                        source +
                        " -> " +
                        destination
                );
                System.out.println(
                        "Seats       : " +
                        selectedSeatLabels
                );
                System.out.println(
                        "Passengers  : " +
                        numberOfSeats
                );
                System.out.println("==========================================");

            } catch (Exception e) {

                conn.rollback();

                System.out.println();
                System.out.println(
                        "Booking failed."
                );

                System.out.println(
                        "Reason: " +
                        e.getMessage()
                );
            }

            conn.setAutoCommit(true);

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }
    }

    public static void showSeatsForBooking(
            int busId
    ) {

        String query =
                "SELECT seat_label, status, row_no, col_no " +
                "FROM seats " +
                "WHERE bus_id = ? " +
                "ORDER BY row_no, col_no";

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        );

                PreparedStatement ps =
                        conn.prepareStatement(query)
        ) {

            ps.setInt(
                    1,
                    busId
            );

            ResultSet rs =
                    ps.executeQuery();

            System.out.println();
            System.out.println("==========================================");
            System.out.println("              SEAT LAYOUT");
            System.out.println("==========================================");
            System.out.println();
            System.out.println("                  FRONT");
            System.out.println();

            int currentRow = -1;

            int available = 0;
            int booked = 0;

            while (rs.next()) {

                int row =
                        rs.getInt("row_no");

                String seat =
                        rs.getString("seat_label");

                int status =
                        rs.getInt("status");

                if (row != currentRow) {

                    if (currentRow != -1) {
                        System.out.println();
                    }

                    currentRow = row;
                }

                if (status == 0) {

                    System.out.printf(
                            "[ %-3s ] ",
                            seat
                    );

                    available++;

                } else {

                    System.out.print(
                            "[  X  ] "
                    );

                    booked++;
                }
            }

            System.out.println();
            System.out.println();
            System.out.println("==========================================");
            System.out.println("[ A1 ] = Available");
            System.out.println("[ X  ] = Booked");
            System.out.println("==========================================");
            System.out.println(
                    "Available Seats : " +
                    available
            );
            System.out.println(
                    "Booked Seats    : " +
                    booked
            );
            System.out.println(
                    "Total Seats     : " +
                    (available + booked)
            );
            System.out.println("==========================================");

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }
    }

    public static Integer getAvailableSeatId(
            int busId,
            String seatLabel
    ) {

        String query =
                "SELECT seat_id " +
                "FROM seats " +
                "WHERE bus_id = ? " +
                "AND UPPER(seat_label) = UPPER(?) " +
                "AND status = 0";

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        );

                PreparedStatement ps =
                        conn.prepareStatement(query)
        ) {

            ps.setInt(
                    1,
                    busId
            );

            ps.setString(
                    2,
                    seatLabel
            );

            ResultSet rs =
                    ps.executeQuery();

            if (rs.next()) {

                return rs.getInt(
                        "seat_id"
                );
            }

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }

        return null;
    }

    public static int getAvailableSeatCount(
            int busId
    ) {

        String query =
                "SELECT COUNT(*) " +
                "FROM seats " +
                "WHERE bus_id = ? " +
                "AND status = 0";

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        );

                PreparedStatement ps =
                        conn.prepareStatement(query)
        ) {

            ps.setInt(
                    1,
                    busId
            );

            ResultSet rs =
                    ps.executeQuery();

            if (rs.next()) {

                return rs.getInt(1);
            }

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }

        return 0;
    }

    public static String getBusName(
            int busId
    ) {

        String query =
                "SELECT bus_name " +
                "FROM buses " +
                "WHERE bus_id = ?";

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        );

                PreparedStatement ps =
                        conn.prepareStatement(query)
        ) {

            ps.setInt(
                    1,
                    busId
            );

            ResultSet rs =
                    ps.executeQuery();

            if (rs.next()) {

                return rs.getString(
                        "bus_name"
                );
            }

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }

        return "Unknown";
    }

    public static String getBusType(
            int busId
    ) {

        String query =
                "SELECT bus_type " +
                "FROM buses " +
                "WHERE bus_id = ?";

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        );

                PreparedStatement ps =
                        conn.prepareStatement(query)
        ) {

            ps.setInt(
                    1,
                    busId
            );

            ResultSet rs =
                    ps.executeQuery();

            if (rs.next()) {

                return rs.getString(
                        "bus_type"
                );
            }

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }

        return "Unknown";
    }

    public static int generateUniquePNR(
            Connection conn
    ) throws SQLException {

        Random random =
                new Random();

        while (true) {

            int pnr =
                    random.nextInt(
                            900000
                    ) + 100000;

            String query =
                    "SELECT pnr " +
                    "FROM bookings " +
                    "WHERE pnr = ?";

            try (
                    PreparedStatement ps =
                            conn.prepareStatement(
                                    query
                            )
            ) {

                ps.setInt(
                        1,
                        pnr
                );

                ResultSet rs =
                        ps.executeQuery();

                if (!rs.next()) {

                    return pnr;
                }
            }
        }
    }

    public static void viewBookingByPNR() {

        System.out.println();
        System.out.println("==========================================");
        System.out.println("             VIEW BOOKING");
        System.out.println("==========================================");

        System.out.print(
                "Enter PNR: "
        );

        int pnr;

        try {

            pnr =
                    Integer.parseInt(
                            s.nextLine().trim()
                    );

        } catch (Exception e) {

            System.out.println(
                    "Invalid PNR."
            );

            return;
        }

        String query =
                "SELECT " +
                "b.pnr, " +
                "b.source, " +
                "b.destination, " +
                "b.booking_date, " +
                "bus.bus_name, " +
                "bus.bus_type, " +
                "s.seat_label, " +
                "bp.name, " +
                "bp.email, " +
                "bp.phone_no, " +
                "bp.gender " +
                "FROM bookings b " +
                "JOIN buses bus ON b.bus_id = bus.bus_id " +
                "JOIN booking_passengers bp ON b.booking_id = bp.booking_id " +
                "JOIN seats s ON bp.seat_id = s.seat_id " +
                "WHERE b.pnr = ? " +
                "ORDER BY bp.passenger_id";

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        );

                PreparedStatement ps =
                        conn.prepareStatement(query)
        ) {

            ps.setInt(
                    1,
                    pnr
            );

            ResultSet rs =
                    ps.executeQuery();

            boolean found = false;

            int count = 0;

            while (rs.next()) {

                if (!found) {

                    found = true;

                    System.out.println();
                    System.out.println(
                            "=========================================="
                    );
                    System.out.println(
                            "             BOOKING DETAILS"
                    );
                    System.out.println(
                            "=========================================="
                    );

                    System.out.println(
                            "PNR         : " +
                            rs.getInt("pnr")
                    );

                    System.out.println(
                            "Bus         : " +
                            rs.getString("bus_name")
                    );

                    System.out.println(
                            "Bus Type    : " +
                            rs.getString("bus_type")
                    );

                    System.out.println(
                            "Route       : " +
                            rs.getString("source") +
                            " -> " +
                            rs.getString("destination")
                    );

                    System.out.println(
                            "Booking Date: " +
                            rs.getTimestamp(
                                    "booking_date"
                            )
                    );

                    System.out.println(
                            "=========================================="
                    );
                }

                count++;

                System.out.println();
                System.out.println(
                        "Passenger " +
                        count
                );

                System.out.println(
                        "Seat   : " +
                        rs.getString("seat_label")
                );

                System.out.println(
                        "Name   : " +
                        rs.getString("name")
                );

                System.out.println(
                        "Email  : " +
                        rs.getString("email")
                );

                System.out.println(
                        "Phone  : " +
                        rs.getString("phone_no")
                );

                System.out.println(
                        "Gender : " +
                        rs.getString("gender")
                );
            }

            if (!found) {

                System.out.println();
                System.out.println(
                        "PNR " +
                        pnr +
                        " not found."
                );

            } else {

                System.out.println();
                System.out.println(
                        "=========================================="
                );

                System.out.println(
                        "Total Passengers / Seats : " +
                        count
                );

                System.out.println(
                        "=========================================="
                );
            }

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }
    }

    public static void cancelBookingByPNR() {

        System.out.println();
        System.out.println("==========================================");
        System.out.println("            CANCEL BOOKING");
        System.out.println("==========================================");

        System.out.print(
                "Enter PNR: "
        );

        int pnr;

        try {

            pnr =
                    Integer.parseInt(
                            s.nextLine().trim()
                    );

        } catch (Exception e) {

            System.out.println(
                    "Invalid PNR."
            );

            return;
        }

        String findQuery =
                "SELECT booking_id, source, destination " +
                "FROM bookings " +
                "WHERE pnr = ?";

        try (
                Connection conn =
                        DriverManager.getConnection(
                                URL,
                                USER,
                                PASSWORD
                        );

                PreparedStatement ps =
                        conn.prepareStatement(findQuery)
        ) {

            ps.setInt(
                    1,
                    pnr
            );

            ResultSet rs =
                    ps.executeQuery();

            if (!rs.next()) {

                System.out.println();
                System.out.println(
                        "PNR " +
                        pnr +
                        " not found."
                );

                return;
            }

            int bookingId =
                    rs.getInt(
                            "booking_id"
                    );

            String source =
                    rs.getString(
                            "source"
                    );

            String destination =
                    rs.getString(
                            "destination"
                    );

            System.out.println();
            System.out.println(
                    "=========================================="
            );

            System.out.println(
                    "PNR   : " +
                    pnr
            );

            System.out.println(
                    "Route : " +
                    source +
                    " -> " +
                    destination
            );

            System.out.println(
                    "=========================================="
            );

            String seatQuery =
                    "SELECT s.seat_label, bp.name " +
                    "FROM booking_passengers bp " +
                    "JOIN seats s ON bp.seat_id = s.seat_id " +
                    "WHERE bp.booking_id = ? " +
                    "ORDER BY bp.passenger_id";

            try (
                    PreparedStatement seatPs =
                            conn.prepareStatement(
                                    seatQuery
                            )
            ) {

                seatPs.setInt(
                        1,
                        bookingId
                );

                ResultSet seatRs =
                        seatPs.executeQuery();

                while (seatRs.next()) {

                    System.out.println(
                            "Seat: " +
                            seatRs.getString(
                                    "seat_label"
                            ) +
                            " | Passenger: " +
                            seatRs.getString(
                                    "name"
                            )
                    );
                }
            }

            System.out.println(
                    "=========================================="
            );

            System.out.print(
                    "Cancel this entire booking? (Yes/No): "
            );

            String confirmation =
                    s.nextLine().trim();

            if (!confirmation.equalsIgnoreCase("Yes")) {

                System.out.println(
                        "Cancellation cancelled."
                );

                return;
            }

            conn.setAutoCommit(false);

            try {

                String releaseSeatsQuery =
                        "UPDATE seats s " +
                        "JOIN booking_passengers bp " +
                        "ON s.seat_id = bp.seat_id " +
                        "SET s.status = 0 " +
                        "WHERE bp.booking_id = ?";

                try (
                        PreparedStatement releasePs =
                                conn.prepareStatement(
                                        releaseSeatsQuery
                                )
                ) {

                    releasePs.setInt(
                            1,
                            bookingId
                    );

                    releasePs.executeUpdate();
                }

                String deletePassengersQuery =
                        "DELETE FROM booking_passengers " +
                        "WHERE booking_id = ?";

                try (
                        PreparedStatement deletePassengerPs =
                                conn.prepareStatement(
                                        deletePassengersQuery
                                )
                ) {

                    deletePassengerPs.setInt(
                            1,
                            bookingId
                    );

                    deletePassengerPs.executeUpdate();
                }

                String deleteBookingQuery =
                        "DELETE FROM bookings " +
                        "WHERE booking_id = ?";

                try (
                        PreparedStatement deleteBookingPs =
                                conn.prepareStatement(
                                        deleteBookingQuery
                                )
                ) {

                    deleteBookingPs.setInt(
                            1,
                            bookingId
                    );

                    deleteBookingPs.executeUpdate();
                }

                conn.commit();

                System.out.println();
                System.out.println(
                        "=========================================="
                );
                System.out.println(
                        "       BOOKING CANCELLED SUCCESSFULLY"
                );
                System.out.println(
                        "=========================================="
                );

                System.out.println(
                        "PNR " +
                        pnr +
                        " has been cancelled."
                );

                System.out.println(
                        "All seats are now available."
                );

                System.out.println(
                        "=========================================="
                );

            } catch (Exception e) {

                conn.rollback();

                System.out.println(
                        "Cancellation failed."
                );

                System.out.println(
                        "Reason: " +
                        e.getMessage()
                );
            }

            conn.setAutoCommit(true);

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " +
                    e.getMessage()
            );
        }
    }
}