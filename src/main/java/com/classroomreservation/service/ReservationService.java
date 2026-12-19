package com.classroomreservation.service;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.exception.UnauthorizedOperationException;
import com.classroomreservation.model.Reservation;
import com.classroomreservation.model.User;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Service interface for classroom reservation management and availability checking.
 */
public interface ReservationService {

    boolean isClassroomAvailable(int classroomId, LocalDate date,
                                 LocalTime startTime, LocalTime endTime) throws ReservationException;

    /**
     * Overloaded method allowing an existing reservation ID to be excluded during updates.
     */
    boolean isClassroomAvailable(int classroomId, LocalDate date,
                                 LocalTime startTime, LocalTime endTime,
                                 Integer excludeReservationId) throws ReservationException;

    String checkAvailabilityMessage(int classroomId, LocalDate date,
                                    LocalTime startTime, LocalTime endTime) throws ReservationException;

    int createReservation(User user, String requesterName, int classroomId, LocalDate date,
                          LocalTime startTime, LocalTime endTime,
                          String purpose, String description)
            throws UnauthorizedOperationException, ReservationException;

    void updateReservation(User user, int reservationId, String requesterName, int classroomId,
                           LocalDate date, LocalTime startTime, LocalTime endTime,
                           String purpose, String description)
            throws UnauthorizedOperationException, ReservationException;

    void cancelReservation(User user, int reservationId)
            throws UnauthorizedOperationException, ReservationException;

    List<Reservation> getAllReservations() throws ReservationException;

    List<Reservation> getReservationHistory(Integer classroomId, String status) throws ReservationException;

    List<Reservation> getReservationsForClassroomWeek(int classroomId, LocalDate weekStart,
                                                      LocalDate weekEnd, boolean includeCancelled) throws ReservationException;

    int getActiveReservationCount() throws ReservationException;

    int getUpcomingReservationCount() throws ReservationException;
}
