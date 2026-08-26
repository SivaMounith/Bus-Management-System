# 🚌 NexBus — Bus Management & Online Booking System

An end-to-end full-stack **Bus Ticket Management & Online Reservation System** built with **Java**, **MySQL Workbench**, **JDBC**, and a **Modern Web Application Frontend** (HTML5, Vanilla CSS, Responsive JavaScript).

---

## 🌟 Key Features

- **⚡ Real-time MySQL Database Sync**: Direct relational mapping with MySQL database schema `pv` via JDBC.
- **🗺️ Dynamic Route & Bus Discovery**: Live search by Source and Destination with popular quick-route shortcuts.
- **💺 Interactive 2D Seat Layout Studio**: Visual cabin layout with driver cockpit, aisle separation, and real-time color-coded seat availability.
- **👥 Multi-Passenger Booking**: Dynamically collects passenger details (Name, Gender, Email, Phone) per chosen seat.
- **🔒 ACID Transaction Safety**: Atomic seat locking and reservation commits (`setAutoCommit(false)`), generating unique 6-digit PNRs.
- **🎫 Digital Boarding Pass / E-Ticket**: Instant confirmation pass with PNR badge, travel details, and one-click print/download capability.
- **🔍 PNR Status & Cancellation**: Instant ticket retrieval with one-click cancellation that releases seats back in MySQL in real time.
- **📊 Live Admin Analytics**: Occupancy rate gauges, fleet size statistics, and transaction ledgers.

---

## 🏗️ Architecture & Tech Stack

- **Backend**: Java 21 (Zero-dependency built-in `HttpServer` & JDBC)
- **Database**: MySQL 8.x / MySQL Workbench (Schema: `pv`)
- **Driver**: `mysql-connector-j-9.2.0.jar`
- **Frontend**: HTML5, Vanilla CSS (Glassmorphism & Responsive Design), Vanilla JavaScript (Single Page Architecture)
- **Console Application**: `bus.java` (CLI Interface)

---

## 📁 Repository Structure

```
├── bus.java                    # Console CLI application
├── connect.java                # Database connection utility
├── BusWebServer.java           # Full-stack Java REST API & HTTP Web Server
├── schema.sql                  # MySQL Workbench schema & sample seed data
├── mysql-connector-j-9.2.0.jar # MySQL JDBC Connector
├── public/
│   ├── index.html              # Modern Web Application UI
│   ├── style.css               # Design System & Responsive Styling
│   └── app.js                  # Frontend SPA Application Logic
├── .gitignore                  # Git ignore configuration
└── README.md                   # Project Documentation
```

---

## 🚀 Getting Started

### 1. Database Setup (MySQL Workbench)
1. Open MySQL Workbench.
2. Run the provided script in [`schema.sql`](schema.sql) to create the database schema `pv` and populate seed routes, buses, and seats.
3. Default credentials configured in Java:
   - **Host**: `localhost:3306`
   - **User**: `root`
   - **Password**: `mounith@2006` *(Adjust in `BusWebServer.java` if different)*

### 2. Run the Web Application
```powershell
# Compile the Java Web Server
javac -cp ".;mysql-connector-j-9.2.0.jar" BusWebServer.java

# Start the Web Server
java -cp ".;mysql-connector-j-9.2.0.jar" BusWebServer
```
Open your browser and navigate to:
👉 **`http://localhost:8080`**

### 3. Run the Console CLI Application (Optional)
```powershell
javac -cp ".;mysql-connector-j-9.2.0.jar" bus.java
java -cp ".;mysql-connector-j-9.2.0.jar" bus
```

---

## 📡 REST API Documentation

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/routes` | Get distinct route pairs |
| `GET` | `/api/buses?source=X&destination=Y` | Search buses on route with live seat counts |
| `GET` | `/api/all-buses` | Get all fleet buses |
| `GET` | `/api/seats?busId=X` | Get 2D seat coordinate matrix & status |
| `POST` | `/api/book` | Process atomic ticket booking & generate PNR |
| `GET` | `/api/pnr?pnr=X` | Fetch ticket details by 6-digit PNR |
| `POST` | `/api/cancel` | Cancel booking by PNR and release seats |
| `GET` | `/api/admin/stats` | Retrieve live system metrics & transaction ledger |

---

## 📝 License
This project is licensed under the MIT License.
