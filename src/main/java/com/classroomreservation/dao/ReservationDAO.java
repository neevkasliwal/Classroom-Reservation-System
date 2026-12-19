package com.classroomreservation.dao;

import com.classroomreservation.model.Reservation;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Interface defining database operations for classroom reservations.
 */
public interface ReservationDAO {

    int insert(Connection conn, Reservation reservation) throws SQLException;

    boolean update(Connection conn, Reservation reservation) throws SQLException;

    boolean cancel(int reservationId) throws SQLException;

    Reservation findById(int reservationId) throws SQLException;

    List<Reservation> findAll() throws SQLException;

    List<Reservation> findByClassroomAndDate(Connection conn, int classroomId, LocalDate date) throws SQLException;

    List<Reservation> findByClassroomAndDateRange(int classroomId, LocalDate startDate,
                                                  LocalDate endDate, boolean includeCancelled) throws SQLException;

    List<Reservation> findOverlapping(Connection conn, int classroomId, LocalDate date,
                                      LocalTime newStart, LocalTime newEnd,
                                      Integer excludeReservationId) throws SQLException;

    List<Reservation> findActiveByDayOfWeek(Connection conn, int classroomId, String dayOfWeek,
                                            LocalTime newStart, LocalTime newEnd) throws SQLException;

    List<Reservation> findHistory(Integer classroomId, String status) throws SQLException;

    int countActiveReservations() throws SQLException;

    int countUpcomingReservations() throws SQLException;
}
