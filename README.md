# Classroom Reservation System

A desktop application built with **Java, JavaFX (FXML + CSS), MySQL, JDBC, and Maven** for managing weekly classroom timetables and conflict-free classroom reservations.

Designed for **BMS College of Engineering (CSE Department)** using the five supplied classroom timetables: **C-206, C-207, C-208, C-209, and C-210**.

---

## 1. Tech Stack

- **Language:** Java (compiled with JDK 21 release target; tested on JDK 26)
- **GUI:** JavaFX 26 (FXML + JavaFX CSS)
- **Database:** MySQL (`classroom_reservation_system`)
- **Connectivity:** JDBC with MySQL Connector/J (`com.mysql:mysql-connector-j`)
- **Build Tool:** Maven
- **Password Security:** Salted `PBKDF2WithHmacSHA256` (built into JDK `javax.crypto`)

---

## 2. Demo Login Credentials

Accounts are stored in the `users` table with salted PBKDF2 password hashes (no plain-text passwords).

| Role | Username | Password | Permissions |
| --- | --- | --- | --- |
| **Teacher** | `teacher1` | `Teacher@123` | View classrooms/timetables, add class, **cancel class**, make/view/update/cancel reservations, view history |
| **Class Representative (CR)** | `cr1` | `CR@123` | View classrooms/timetables, add class, make/view reservations, view history (**cannot cancel classes** or modify/cancel reservations) |

To generate a hash for a new user:

```bash
java -cp target/classes com.classroomreservation.util.PasswordUtil "YourPassword"
```

---

## 3. Classroom Timetable Summary

All **173 scheduled classes** across **5 classrooms** (48 weekly slots each, Monday–Saturday) were extracted directly from the five supplied timetable sheets and reconciled against their printed free-slot totals:

| Classroom | Occupied Classes | Free Slots | Utilization |
| --- | :---: | :---: | :---: |
| C-206 | 41 | 7 / 48 | 85% |
| C-207 | 32 | 16 / 48 | 67% |
| C-208 | 28 | 20 / 48 | 58% |
| C-209 | 37 | 11 / 48 | 77% |
| C-210 | 35 | 13 / 48 | 73% |
| **Total** | **173** | **67 / 240** | **72%** |

Slot timings from the sheets:
- **Slot 1:** 08:00 AM – 08:55 AM
- **Slot 2:** 08:55 AM – 09:50 AM
- **Slot 3:** Sem 5/7: 09:50 AM – 10:45 AM | Sem 1/3: 10:20 AM – 11:15 AM
- **Slot 4:** 11:15 AM – 12:10 PM
- **Slot 5:** 12:10 PM – 01:05 PM
- **Slot 6:** Sem 5/7: 01:05 PM – 02:00 PM | Sem 1/3: 02:00 PM – 02:55 PM
- **Slot 7:** 02:55 PM – 03:50 PM
- **Slot 8:** 03:50 PM – 04:45 PM

---

## 4. Database Setup (MySQL)

1. Ensure MySQL Server is running on `localhost:3306`.
2. Import [`database.sql`](database.sql) using MySQL CLI or MySQL Workbench:

   ```bash
   mysql -u root -p < database.sql
   ```

3. Update database credentials in [`src/main/resources/db.properties`](src/main/resources/db.properties):

   ```properties
   db.url=jdbc:mysql://localhost:3306/classroom_reservation_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata
   db.username=root
   db.password=YOUR_MYSQL_PASSWORD
   ```

---

## 5. How to Build and Run

```bash
# Option 1: Using the included launcher script (works without global Maven)
./run.sh

# Option 2: Using Maven
mvn clean compile
mvn javafx:run
```

If Maven is not installed globally, `./run.sh` launches the already-compiled desktop app directly using the cached JavaFX 26 and MySQL Connector/J libraries in `~/.m2`. You can also install Maven via `brew install maven` or run from IntelliJ IDEA / VS Code.

---

## 6. Key OOP & Engineering Highlights (For Viva)

- **Abstraction & Inheritance:** Abstract `User` class extended by `Teacher` and `ClassRepresentative`.
- **Polymorphism:** `canCancelClass()`, `canManageReservations()`, and `getRoleDisplayName()` are overridden in each subclass.
- **Encapsulation:** Private attributes with public getters/setters in `User`, `Classroom`, `Timetable`, and `Reservation`.
- **Interfaces:** `ReservationDAO` / `ReservationDAOImpl` and `ReservationService` / `ReservationServiceImpl`.
- **Method Overloading:** `TimetableDAO.findByClassroomAndDay(...)`, `ReservationService.isClassroomAvailable(...)`, and `AlertUtil.showError(...)`.
- **Static & Final Constants:** Role constants, status constants, day lists, slot timings, and PBKDF2 configuration.
- **Role Security (Frontend + Backend):** CR cannot see the **Cancel Class** menu option AND `AuthorizationService.requireCanCancelClass(user)` throws `UnauthorizedOperationException("Access Denied: Only teachers are authorized to cancel scheduled classes.")` in the service layer.
- **Conflict Detection:** Interval overlap formula `existing_start < new_end AND existing_end > new_start` checked against both active `timetable` entries and active `reservations`.
- **Transactions & Locking:** Uses `conn.setAutoCommit(false)` and `SELECT classroom_name FROM classrooms WHERE classroom_id = ? FOR UPDATE` to prevent double-booking race conditions.
- **Soft Deletes:** Cancelled classes and cancelled reservations keep their rows with `status = 'CANCELLED'`.

---

## 7. Project Structure

```text
├── pom.xml
├── database.sql
├── README.md
└── src/main/
    ├── java/com/classroomreservation/
    │   ├── Main.java
    │   ├── model/         (User, Teacher, ClassRepresentative, Classroom, Timetable, Reservation)
    │   ├── dao/           (UserDAO, ClassroomDAO, TimetableDAO, ReservationDAO, ReservationDAOImpl)
    │   ├── service/       (AuthorizationService, TimetableService, ReservationService, ReservationServiceImpl)
    │   ├── database/      (DatabaseConnection)
    │   ├── exception/     (ReservationException, UnauthorizedOperationException)
    │   ├── util/          (PasswordUtil, SessionManager, ValidationUtil, AlertUtil)
    │   └── controller/    (LoginController, DashboardController, DashboardHomeController,
    │                       ClassroomController, TimetableController, AddClassController,
    │                       CancelClassController, ReservationController,
    │                       ManageReservationController, ReservationHistoryController)
    └── resources/
        ├── db.properties
        ├── css/style.css
        └── fxml/          (Login, Dashboard, DashboardHome, Classrooms, Timetable,
                            AddClass, CancelClass, Reservation, ManageReservations,
                            ReservationHistory)
```
