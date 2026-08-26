-- ===================================================
-- Bus Management System — MySQL Workbench Database Schema
-- Database: pv
-- ===================================================

CREATE DATABASE IF NOT EXISTS pv;
USE pv;

-- 1. Routes Table
CREATE TABLE IF NOT EXISTS routes (
    route_id INT AUTO_INCREMENT PRIMARY KEY,
    source VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL
);

-- 2. Buses Table
CREATE TABLE IF NOT EXISTS buses (
    bus_id INT AUTO_INCREMENT PRIMARY KEY,
    bus_name VARCHAR(100) NOT NULL,
    bus_type VARCHAR(50) NOT NULL,
    route_id INT NOT NULL,
    FOREIGN KEY (route_id) REFERENCES routes(route_id) ON DELETE CASCADE
);

-- 3. Seats Table
CREATE TABLE IF NOT EXISTS seats (
    seat_id INT AUTO_INCREMENT PRIMARY KEY,
    bus_id INT NOT NULL,
    row_no INT NOT NULL,
    col_no INT NOT NULL,
    seat_label VARCHAR(10) NOT NULL,
    status INT DEFAULT 0 COMMENT '0 = Available, 1 = Booked',
    FOREIGN KEY (bus_id) REFERENCES buses(bus_id) ON DELETE CASCADE
);

-- 4. Bookings Table
CREATE TABLE IF NOT EXISTS bookings (
    booking_id INT AUTO_INCREMENT PRIMARY KEY,
    pnr INT UNIQUE NOT NULL,
    bus_id INT NOT NULL,
    source VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    journey_date DATE,
    FOREIGN KEY (bus_id) REFERENCES buses(bus_id) ON DELETE CASCADE
);

-- 5. Booking Passengers Table
CREATE TABLE IF NOT EXISTS booking_passengers (
    passenger_id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id INT NOT NULL,
    seat_id INT NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    phone_no VARCHAR(20) NOT NULL,
    gender VARCHAR(20) NOT NULL,
    FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE,
    FOREIGN KEY (seat_id) REFERENCES seats(seat_id) ON DELETE CASCADE
);

-- ===================================================
-- Initial Sample Seed Data
-- ===================================================

-- Insert Routes
INSERT INTO routes (route_id, source, destination) VALUES
(1, 'Chennai', 'Karur'),
(2, 'Karur', 'Salem')
ON DUPLICATE KEY UPDATE source=VALUES(source), destination=VALUES(destination);

-- Insert Buses
INSERT INTO buses (bus_id, bus_name, bus_type, route_id) VALUES
(1, 'A Travels', 'AC Sleeper', 1),
(2, 'B Travels', 'AC Seater', 1),
(3, 'C Travels', 'AC Sleeper', 2),
(4, 'D Travels', 'AC Seater', 2),
(5, 'E Travels', 'Non AC Sleeper', 2)
ON DUPLICATE KEY UPDATE bus_name=VALUES(bus_name), bus_type=VALUES(bus_type), route_id=VALUES(route_id);

-- Insert 18 Seats for Bus 1 (6 rows x 3 cols: A1..F3)
INSERT IGNORE INTO seats (bus_id, row_no, col_no, seat_label, status) VALUES
(1, 0, 0, 'A1', 0), (1, 0, 1, 'A2', 0), (1, 0, 2, 'A3', 0),
(1, 1, 0, 'B1', 0), (1, 1, 1, 'B2', 0), (1, 1, 2, 'B3', 0),
(1, 2, 0, 'C1', 0), (1, 2, 1, 'C2', 0), (1, 2, 2, 'C3', 0),
(1, 3, 0, 'D1', 0), (1, 3, 1, 'D2', 0), (1, 3, 2, 'D3', 0),
(1, 4, 0, 'E1', 0), (1, 4, 1, 'E2', 0), (1, 4, 2, 'E3', 0),
(1, 5, 0, 'F1', 0), (1, 5, 1, 'F2', 0), (1, 5, 2, 'F3', 0);
