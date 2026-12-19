package com.classroomreservation.controller;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.model.Reservation;
import com.classroomreservation.model.Timetable;
import com.classroomreservation.service.ReservationService;
import com.classroomreservation.service.ReservationServiceImpl;
import com.classroomreservation.service.TimetableService;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import com.classroomreservation.util.ValidationUtil;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * Displays the weekly timetable grid (Monday–Saturday, Slots 1–8) for a selected
 * classroom AND date/week, overlaying active and cancelled reservations from MySQL.
 */
public class TimetableController {

    private record SlotDef(String label, String timeHint, LocalTime windowStart, LocalTime windowEnd) {}

    private static final DateTimeFormatter SHORT_DATE_FMT = DateTimeFormatter.ofPattern("dd MMM");
    private static final DateTimeFormatter RANGE_DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private static final List<SlotDef> STANDARD_SLOTS = List.of(
            new SlotDef("Slot 1", "08:00 - 08:55", LocalTime.of(8, 0), LocalTime.of(8, 55)),
            new SlotDef("Slot 2", "08:55 - 09:50", LocalTime.of(8, 55), LocalTime.of(9, 50)),
            new SlotDef("Slot 3", "S5/7: 09:50-10:45\nS1/3: 10:20-11:15", LocalTime.of(9, 50), LocalTime.of(11, 15)),
            new SlotDef("Slot 4", "11:15 - 12:10", LocalTime.of(11, 15), LocalTime.of(12, 10)),
            new SlotDef("Slot 5", "12:10 - 13:05", LocalTime.of(12, 10), LocalTime.of(13, 5)),
            new SlotDef("Slot 6", "S5/7: 13:05-14:00\nS1/3: 14:00-14:55", LocalTime.of(13, 5), LocalTime.of(14, 55)),
            new SlotDef("Slot 7", "14:55 - 15:50", LocalTime.of(14, 55), LocalTime.of(15, 50)),
            new SlotDef("Slot 8", "15:50 - 16:45", LocalTime.of(15, 50), LocalTime.of(16, 45))
    );

    @FXML private ComboBox<Classroom> classroomCombo;
    @FXML private DatePicker datePicker;
    @FXML private CheckBox showCancelledCheck;
    @FXML private Label weekRangeLabel;
    @FXML private Label summaryLabel;
    @FXML private GridPane timetableGrid;

    private final TimetableService timetableService = new TimetableService();
    private final ReservationService reservationService = new ReservationServiceImpl();

    @FXML
    public void initialize() {
        LocalDate initialDate = SessionManager.getSelectedDate() != null
                ? SessionManager.getSelectedDate()
                : LocalDate.now();
        // If today/initial date is Sunday, show the upcoming Monday–Saturday week clearly
        datePicker.setValue(initialDate);

        try {
            List<Classroom> classrooms = timetableService.getAllClassroomsWithStatus();
            classroomCombo.getItems().setAll(classrooms);

            Classroom preferred = SessionManager.getSelectedClassroom();
            if (preferred != null) {
                for (Classroom c : classrooms) {
                    if (c.getClassroomId() == preferred.getClassroomId()) {
                        classroomCombo.setValue(c);
                        break;
                    }
                }
            }
            if (classroomCombo.getValue() == null && !classrooms.isEmpty()) {
                classroomCombo.setValue(classrooms.get(0));
            }
            handleLoadTimetable();
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
    }

    @FXML
    private void handlePrevWeek() {
        LocalDate current = datePicker.getValue() == null ? LocalDate.now() : datePicker.getValue();
        datePicker.setValue(current.minusWeeks(1));
        handleLoadTimetable();
    }

    @FXML
    private void handleNextWeek() {
        LocalDate current = datePicker.getValue() == null ? LocalDate.now() : datePicker.getValue();
        datePicker.setValue(current.plusWeeks(1));
        handleLoadTimetable();
    }

    @FXML
    private void handleToday() {
        datePicker.setValue(LocalDate.now());
        handleLoadTimetable();
    }

    @FXML
    private void handleLoadTimetable() {
        Classroom selected = classroomCombo.getValue();
        if (selected == null) {
            return;
        }
        LocalDate selectedDate = datePicker.getValue() == null ? LocalDate.now() : datePicker.getValue();
        if (datePicker.getValue() == null) {
            datePicker.setValue(selectedDate);
        }

        SessionManager.setSelectedClassroom(selected);
        SessionManager.setSelectedDate(selectedDate);

        // Compute Monday–Saturday of the week containing selectedDate
        // (For Sunday, show the upcoming Monday–Saturday so the user sees the next active week)
        LocalDate weekMonday = selectedDate.getDayOfWeek() == DayOfWeek.SUNDAY
                ? selectedDate.plusDays(1)
                : selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekSaturday = weekMonday.plusDays(5);

        try {
            boolean includeCancelled = showCancelledCheck.isSelected();
            List<Timetable> classEntries = timetableService.getTimetableForClassroom(
                    selected.getClassroomId(), includeCancelled);
            List<Reservation> weekReservations = reservationService.getReservationsForClassroomWeek(
                    selected.getClassroomId(), weekMonday, weekSaturday, includeCancelled);

            String sundayNote = selectedDate.getDayOfWeek() == DayOfWeek.SUNDAY
                    ? "  (Sunday selected — showing upcoming week)"
                    : "  •  Selected: " + selectedDate.format(RANGE_DATE_FMT);
            weekRangeLabel.setText("Week: " + weekMonday.format(SHORT_DATE_FMT)
                    + " – " + weekSaturday.format(RANGE_DATE_FMT) + sundayNote);

            renderGrid(selected, selectedDate, weekMonday, classEntries, weekReservations);
        } catch (ReservationException e) {
            AlertUtil.showError("Timetable Error", e.getMessage());
        }
    }

    private void renderGrid(Classroom room, LocalDate selectedDate, LocalDate weekMonday,
                            List<Timetable> classEntries, List<Reservation> weekReservations) {
        timetableGrid.getChildren().clear();
        timetableGrid.getColumnConstraints().clear();

        // Column 0: Slot label, Columns 1..6: Monday..Saturday
        ColumnConstraints slotCol = new ColumnConstraints();
        slotCol.setMinWidth(120);
        slotCol.setPrefWidth(130);
        timetableGrid.getColumnConstraints().add(slotCol);

        for (int d = 0; d < ValidationUtil.DAYS_OF_WEEK.size(); d++) {
            ColumnConstraints dayCol = new ColumnConstraints();
            dayCol.setHgrow(Priority.ALWAYS);
            dayCol.setMinWidth(135);
            dayCol.setPrefWidth(160);
            timetableGrid.getColumnConstraints().add(dayCol);
        }

        // Header row showing Day Name + Calendar Date
        timetableGrid.add(createHeaderLabel("Time Slot", false), 0, 0);
        List<LocalDate> weekDates = new ArrayList<>();
        for (int d = 0; d < ValidationUtil.DAYS_OF_WEEK.size(); d++) {
            LocalDate colDate = weekMonday.plusDays(d);
            weekDates.add(colDate);
            String dayLabel = ValidationUtil.DAYS_OF_WEEK.get(d) + "\n" + colDate.format(SHORT_DATE_FMT);
            boolean isSelectedDay = colDate.equals(selectedDate);
            timetableGrid.add(createHeaderLabel(dayLabel, isSelectedDay), d + 1, 0);
        }

        long activeClasses = classEntries.stream().filter(t -> !t.isCancelled()).count();
        long cancelledClasses = classEntries.stream().filter(Timetable::isCancelled).count();
        long activeReservations = weekReservations.stream()
                .filter(r -> Reservation.STATUS_ACTIVE.equalsIgnoreCase(r.getStatus())).count();
        int freeSlots = 0;

        List<Timetable> matchedClasses = new ArrayList<>();
        List<Reservation> matchedReservations = new ArrayList<>();

        for (int s = 0; s < STANDARD_SLOTS.size(); s++) {
            SlotDef slot = STANDARD_SLOTS.get(s);
            timetableGrid.add(createSlotLabel(slot), 0, s + 1);

            for (int d = 0; d < ValidationUtil.DAYS_OF_WEEK.size(); d++) {
                String day = ValidationUtil.DAYS_OF_WEEK.get(d);
                LocalDate colDate = weekDates.get(d);

                List<Timetable> cellClasses = classEntries.stream()
                        .filter(t -> day.equalsIgnoreCase(t.getDayOfWeek()))
                        .filter(t -> ValidationUtil.isOverlapping(t.getStartTime(), t.getEndTime(), slot.windowStart, slot.windowEnd))
                        .toList();

                List<Reservation> cellReservations = weekReservations.stream()
                        .filter(r -> colDate.equals(r.getReservationDate()))
                        .filter(r -> ValidationUtil.isOverlapping(r.getStartTime(), r.getEndTime(), slot.windowStart, slot.windowEnd))
                        .toList();

                if (cellClasses.isEmpty() && cellReservations.isEmpty()) {
                    timetableGrid.add(createFreeCell(), d + 1, s + 1);
                    freeSlots++;
                } else {
                    matchedClasses.addAll(cellClasses);
                    matchedReservations.addAll(cellReservations);
                    timetableGrid.add(createCombinedCell(cellClasses, cellReservations), d + 1, s + 1);
                }
            }
        }

        // Extra row for any classes or reservations outside standard 08:00 - 16:45 hours
        List<Timetable> extraClasses = classEntries.stream()
                .filter(e -> !matchedClasses.contains(e)).toList();
        List<Reservation> extraReservations = weekReservations.stream()
                .filter(r -> !matchedReservations.contains(r)).toList();

        if (!extraClasses.isEmpty() || !extraReservations.isEmpty()) {
            int extraRow = STANDARD_SLOTS.size() + 1;
            SlotDef extraDef = new SlotDef("Extra Hours", "Outside\n08:00 - 16:45", LocalTime.MIN, LocalTime.MAX);
            timetableGrid.add(createSlotLabel(extraDef), 0, extraRow);
            for (int d = 0; d < ValidationUtil.DAYS_OF_WEEK.size(); d++) {
                String day = ValidationUtil.DAYS_OF_WEEK.get(d);
                LocalDate colDate = weekDates.get(d);
                List<Timetable> dayExtraClasses = extraClasses.stream()
                        .filter(t -> day.equalsIgnoreCase(t.getDayOfWeek())).toList();
                List<Reservation> dayExtraRes = extraReservations.stream()
                        .filter(r -> colDate.equals(r.getReservationDate())).toList();
                timetableGrid.add(
                        (dayExtraClasses.isEmpty() && dayExtraRes.isEmpty())
                                ? createFreeCell()
                                : createCombinedCell(dayExtraClasses, dayExtraRes),
                        d + 1, extraRow);
            }
        }

        summaryLabel.setText(room.getClassroomName()
                + "  •  Active Classes: " + activeClasses
                + "  •  Reservations this Week: " + activeReservations
                + "  •  Cancelled Classes: " + cancelledClasses
                + "  •  Open Grid Slots: " + freeSlots + "/48");
    }

    private Label createHeaderLabel(String text, boolean highlighted) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add(highlighted ? "tt-header-cell-selected" : "tt-header-cell");
        lbl.setMaxWidth(Double.MAX_VALUE);
        lbl.setWrapText(true);
        lbl.setStyle("-fx-text-alignment: center;");
        return lbl;
    }

    private VBox createSlotLabel(SlotDef slot) {
        VBox box = new VBox(2);
        box.getStyleClass().add("tt-slot-label");
        box.setMinHeight(74);
        box.setAlignment(Pos.CENTER);

        Label title = new Label(slot.label);
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: #0F2A56;");
        Label time = new Label(slot.timeHint);
        time.setStyle("-fx-font-size: 10px; -fx-text-fill: #475569; -fx-text-alignment: center;");
        time.setWrapText(true);
        time.setAlignment(Pos.CENTER);

        box.getChildren().addAll(title, time);
        return box;
    }

    private VBox createFreeCell() {
        VBox box = new VBox();
        box.getStyleClass().add("tt-cell-free");
        box.setMinHeight(74);
        Label free = new Label("AVAILABLE");
        free.getStyleClass().add("tt-free-text");
        box.getChildren().add(free);
        return box;
    }

    private VBox createCombinedCell(List<Timetable> cellClasses, List<Reservation> cellReservations) {
        VBox wrapper = new VBox(4);
        wrapper.setMinHeight(74);

        for (Timetable t : cellClasses) {
            VBox box = new VBox(2);
            box.setMaxWidth(Double.MAX_VALUE);
            VBox.setVgrow(box, Priority.ALWAYS);

            if (t.isCancelled()) {
                box.getStyleClass().add("tt-cell-cancelled");
                Label subj = new Label(t.getSubjectName() + " (CANCELLED)");
                subj.getStyleClass().add("tt-cancelled-text");
                subj.setWrapText(true);
                Label time = new Label(t.getTimeRangeFormatted());
                time.getStyleClass().add("tt-meta");
                Label fac = new Label(formatFaculty(t));
                fac.getStyleClass().add("tt-meta");
                box.getChildren().addAll(subj, time, fac);
            } else {
                box.getStyleClass().add("tt-cell-class");
                Label subj = new Label(t.getSubjectName());
                subj.getStyleClass().add("tt-subject");
                subj.setWrapText(true);
                Label time = new Label(t.getTimeRangeFormatted());
                time.getStyleClass().add("tt-meta");
                Label fac = new Label(formatFaculty(t));
                fac.getStyleClass().add("tt-meta");
                fac.setWrapText(true);
                box.getChildren().addAll(subj, time, fac);

                if (t.getSectionInfo() != null && !t.getSectionInfo().isBlank()) {
                    Label sec = new Label(t.getSectionInfo());
                    sec.setStyle("-fx-font-size: 9.5px; -fx-text-fill: #475569;");
                    sec.setWrapText(true);
                    box.getChildren().add(sec);
                }
            }
            wrapper.getChildren().add(box);
        }

        for (Reservation r : cellReservations) {
            boolean isCancelled = Reservation.STATUS_CANCELLED.equalsIgnoreCase(r.getStatus());
            VBox box = new VBox(2);
            box.setMaxWidth(Double.MAX_VALUE);
            VBox.setVgrow(box, Priority.ALWAYS);

            if (isCancelled) {
                box.getStyleClass().add("tt-cell-cancelled");
                Label title = new Label("RESERVED: " + r.getPurpose() + " (CANCELLED)");
                title.getStyleClass().add("tt-cancelled-text");
                title.setWrapText(true);
                Label time = new Label(r.getStartTimeFormatted() + " - " + r.getEndTimeFormatted());
                time.getStyleClass().add("tt-meta");
                Label by = new Label("By: " + r.getUserName() + " (#" + r.getReservationId() + ")");
                by.getStyleClass().add("tt-meta");
                by.setWrapText(true);
                box.getChildren().addAll(title, time, by);
            } else {
                box.getStyleClass().add("tt-cell-reservation");
                Label title = new Label("RESERVED: " + r.getPurpose());
                title.getStyleClass().add("tt-reservation-title");
                title.setWrapText(true);
                Label time = new Label(r.getStartTimeFormatted() + " - " + r.getEndTimeFormatted());
                time.getStyleClass().add("tt-meta");
                Label by = new Label("By: " + r.getUserName() + " (ID #" + r.getReservationId() + ")");
                by.getStyleClass().add("tt-meta");
                by.setWrapText(true);
                box.getChildren().addAll(title, time, by);
            }
            wrapper.getChildren().add(box);
        }
        return wrapper;
    }

    private String formatFaculty(Timetable t) {
        return (t.getFacultyName() == null || t.getFacultyName().isBlank())
                ? "Faculty: -"
                : "Faculty: " + t.getFacultyName();
    }
}
