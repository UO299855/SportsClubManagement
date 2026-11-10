package ips.clubmanagement.ui.member.reservation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.text.ParseException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.member.MemberService;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;
import ips.clubmanagement.ui.util.ComboUtil;

public class MakeReservationPanel extends AbstractTerminalScreen<Member> {

    private static final String TITLE = "Reservar instalación";

    private static final Set<FacilityType> RESERVABLE_TYPES =
            Set.of(
                    FacilityType.POOL,
                    FacilityType.GYM,
                    FacilityType.PADEL,
                    FacilityType.FOOTBALL
            );

    private final FacilityService facilityService =
            Factories.service.createFacilityService();

    private final MemberService memberService =
            Factories.service.createMemberService();

    private final ReservationService reservationService =
            Factories.service.createReservationService();

    private Member member;
    private JPanel centerPanel;
    private JPanel participantsPanel;

    private JComboBox<Facility> facilityCombo;
    private JSpinner dateSpinner;
    private JComboBox<String> timeCombo;
    private JComboBox<Integer> durationCombo;
    private JList<Member> participantsList;
    private JTextField participantSearchField;
    private JLabel selectedParticipantsLabel;

    // La seleccion no depende del filtro visible de la lista.
    private final List<Member> allAvailableMembers = new ArrayList<>();
    private final Set<Integer> selectedParticipantIds = new LinkedHashSet<>();
    private boolean updatingParticipantList = false;

    private JLabel memberLabel;
    private JLabel infoLabel;
    private JLabel resultLabel;

    private JButton checkButton;
    private JButton reserveButton;

    public MakeReservationPanel(MemberPanel parent) {
        super(parent);
    }

    @Override
    public String getScreenTitle() {
        return TITLE;
    }

    @Override
    public boolean isAvailable(Member selected) {
        return selected != null && selected.getId() != null;
    }

    @Override
    public JPanel getCenterPanel() {

        if (centerPanel != null) {
            return centerPanel;
        }

        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(
                BorderFactory.createEmptyBorder(15, 20, 20, 20)
        );

        memberLabel = new JLabel("Socio: -");
        centerPanel.add(memberLabel, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(
                BorderFactory.createTitledBorder("Datos de la reserva")
        );

        facilityCombo = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(
                facilityCombo,
                Facility::getName
        );

        facilityCombo.addActionListener(e -> {
            updateFacilitySelection();
            invalidateCheck();
        });

        infoLabel = new JLabel("Selecciona una instalación.");

        // Date selector
        dateSpinner = new JSpinner(
                new SpinnerDateModel()
        );

        JSpinner.DateEditor dateEditor =
                new JSpinner.DateEditor(dateSpinner, "dd/MM/yyyy");

        dateSpinner.setEditor(dateEditor);
        dateSpinner.addChangeListener(e -> invalidateCheck());

        // Time selector
        timeCombo = new JComboBox<>();
        timeCombo.setEditable(true);

        loadTimeOptions();

        timeCombo.addActionListener(e -> invalidateCheck());

        // Invalidate a previous check when the time is edited manually
        if (timeCombo.getEditor().getEditorComponent()
                instanceof JTextField field) {

            field.getDocument().addDocumentListener(
                    new DocumentListener() {

                        @Override
                        public void insertUpdate(DocumentEvent e) {
                            invalidateCheck();
                        }

                        @Override
                        public void removeUpdate(DocumentEvent e) {
                            invalidateCheck();
                        }

                        @Override
                        public void changedUpdate(DocumentEvent e) {
                            invalidateCheck();
                        }
                    }
            );
        }

        // Duration selector
        durationCombo = new JComboBox<>(
                new Integer[]{1, 2}
        );

        durationCombo.addActionListener(e -> invalidateCheck());

        participantsList = new JList<>(
                new DefaultListModel<>()
        );

        participantsList.setVisibleRowCount(7);
        participantsList.setSelectionMode(
                ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
        );

        participantsList.setCellRenderer(
                new DefaultListCellRenderer() {

                    @Override
                    public java.awt.Component getListCellRendererComponent(
                            JList<?> list,
                            Object value,
                            int index,
                            boolean isSelected,
                            boolean cellHasFocus) {

                        JLabel label =
                                (JLabel) super.getListCellRendererComponent(
                                        list,
                                        value,
                                        index,
                                        isSelected,
                                        cellHasFocus
                                );

                        if (value instanceof Member m) {
                            label.setText(
                                    m.getName() + " (#" + m.getId() + ")"
                            );
                        }

                        return label;
                    }
                }
        );

        participantsList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !updatingParticipantList) {
                saveVisibleParticipantSelection();
                updateSelectedParticipantsLabel();
                invalidateCheck();
            }
        });

        participantsPanel = new JPanel(new BorderLayout(0, 5));

        JPanel searchPanel = new JPanel(new BorderLayout(0, 5));
        searchPanel.add(
                new JLabel("Otros participantes (el organizador ya está incluido):"),
                BorderLayout.NORTH
        );

        participantSearchField = new JTextField();
        participantSearchField.setToolTipText("Buscar por nombre o numero de socio");
        participantSearchField.putClientProperty("JTextField.placeholderText",
                "Buscar socio por nombre o ID...");
        participantSearchField.getDocument().addDocumentListener(
                new DocumentListener() {
                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        filterParticipants();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        filterParticipants();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        filterParticipants();
                    }
                }
        );
        searchPanel.add(participantSearchField, BorderLayout.CENTER);
        participantsPanel.add(searchPanel, BorderLayout.NORTH);

        participantsPanel.add(
                new JScrollPane(participantsList),
                BorderLayout.CENTER
        );

        JPanel footer = new JPanel(new BorderLayout(8, 4));
        selectedParticipantsLabel = new JLabel("Seleccionados: 0 + organizador = 1");
        footer.add(selectedParticipantsLabel, BorderLayout.CENTER);

        JButton clearSelectedButton = new JButton("Limpiar seleccion");
        clearSelectedButton.addActionListener(e -> {
            selectedParticipantIds.clear();
            filterParticipants();
            invalidateCheck();
        });
        footer.add(clearSelectedButton, BorderLayout.EAST);
        footer.add(new JLabel(
                "Ctrl + clic para elegir varios socios. La busqueda conserva la seleccion.",
                SwingConstants.LEFT
        ), BorderLayout.SOUTH);
        participantsPanel.add(footer, BorderLayout.SOUTH);

        addRow(form, 0, new JLabel("Instalación:"));
        addRow(form, 1, facilityCombo);
        addRow(form, 2, infoLabel);

        addRow(form, 3, new JLabel("Fecha:"));
        addRow(form, 4, dateSpinner);

        addRow(form, 5, new JLabel("Hora:"));
        addRow(form, 6, timeCombo);

        addRow(form, 7, new JLabel("Duración (horas):"));
        addRow(form, 8, durationCombo);

        addRow(form, 9, participantsPanel);

        centerPanel.add(
                new JScrollPane(form),
                BorderLayout.CENTER
        );

        checkButton = new JButton(
                "Comprobar disponibilidad y bonos"
        );

        checkButton.addActionListener(e -> checkReservation());

        reserveButton = new JButton("Confirmar reserva");
        reserveButton.setEnabled(false);

        reserveButton.addActionListener(e -> createReservation());

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        buttons.add(checkButton);
        buttons.add(reserveButton);

        resultLabel = new JLabel(
                "Comprueba el horario y los bonos antes de reservar."
        );

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(resultLabel, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        centerPanel.add(bottom, BorderLayout.SOUTH);

        updateFacilitySelection();

        return centerPanel;
    }

    private void addRow(
            JPanel form,
            int row,
            java.awt.Component component) {

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(6, 10, 6, 10);

        form.add(component, gbc);
    }

    private void loadTimeOptions() {

        timeCombo.removeAllItems();

        for (int hour = 8; hour <= 19; hour++) {
            timeCombo.addItem(
                    String.format("%02d:00", hour)
            );

            timeCombo.addItem(
                    String.format("%02d:30", hour)
            );
        }
    }

    @Override
    public void onShow(Member selected) {

        member = selected;

        memberLabel.setText(
                member == null
                        ? "Socio: -"
                        : "Socio: " + member.getName()
        );

        LocalDate tomorrow = LocalDate.now().plusDays(1);

        Date defaultDate = Date.from(
                tomorrow.atStartOfDay(
                        ZoneId.systemDefault()
                ).toInstant()
        );

        dateSpinner.setValue(defaultDate);

        timeCombo.setSelectedItem("10:00");
        durationCombo.setSelectedItem(1);

        loadFacilities();
        loadMembers();

        updateFacilitySelection();
        invalidateCheck();
    }

    @Override
    public void onLeave() {
        member = null;
        invalidateCheck();
    }

    private void loadFacilities() {

        facilityCombo.removeAllItems();

        try {

            var facilities = facilityService
                    .getAllFacilities()
                    .stream()
                    .filter(f -> f.getId() != null
                            && RESERVABLE_TYPES.contains(f.getType()))
                    .sorted(
                            Comparator.comparing(Facility::getName)
                    )
                    .toList();

            for (Facility facility : facilities) {
                facilityCombo.addItem(facility);
            }

            checkButton.setEnabled(
                    member != null && !facilities.isEmpty()
            );

        } catch (RuntimeException e) {

            checkButton.setEnabled(false);

            showError(
                    "No se han podido cargar las instalaciones.",
                    e
            );
        }
    }

    private void loadMembers() {

        allAvailableMembers.clear();
        selectedParticipantIds.clear();
        if (participantSearchField != null) {
            participantSearchField.setText("");
        }

        try {
            // El organizador no aparece en la lista: ya esta incluido.
            memberService.findAll()
                    .stream()
                    .filter(m -> m.getId() != null
                            && (member == null
                            || !m.getId().equals(member.getId())))
                    .sorted(Comparator.comparing(Member::getName))
                    .forEach(allAvailableMembers::add);

        } catch (RuntimeException e) {
            showError("No se han podido cargar los socios.", e);
        }

        filterParticipants();
    }

    private void filterParticipants() {
        if (participantsList == null || participantSearchField == null) {
            return;
        }

        String search = participantSearchField.getText()
                .trim().toLowerCase(Locale.ROOT);
        DefaultListModel<Member> filtered = new DefaultListModel<>();
        List<Integer> selectedIndices = new ArrayList<>();

        for (Member candidate : allAvailableMembers) {
            String name = candidate.getName() == null
                    ? "" : candidate.getName().toLowerCase(Locale.ROOT);
            String id = String.valueOf(candidate.getId());

            if (!name.contains(search) && !id.contains(search)) {
                continue;
            }

            int index = filtered.size();
            filtered.addElement(candidate);
            if (selectedParticipantIds.contains(candidate.getId())) {
                selectedIndices.add(index);
            }
        }

        // El cambio de modelo y la restauracion de seleccion no deben
        // desmarcar los socios elegidos que estan ocultos por el filtro.
        updatingParticipantList = true;
        try {
            participantsList.setModel(filtered);
            for (int index : selectedIndices) {
                participantsList.addSelectionInterval(index, index);
            }
        } finally {
            updatingParticipantList = false;
        }

        updateSelectedParticipantsLabel();
    }

    private void saveVisibleParticipantSelection() {
        // Solo se actualizan los socios visibles. Los que no cumplen
        // el filtro conservan su seleccion previa.
        for (int i = 0; i < participantsList.getModel().getSize(); i++) {
            Member candidate = participantsList.getModel().getElementAt(i);
            selectedParticipantIds.remove(candidate.getId());
        }

        for (Member selected : participantsList.getSelectedValuesList()) {
            selectedParticipantIds.add(selected.getId());
        }
    }

    private void updateSelectedParticipantsLabel() {
        if (selectedParticipantsLabel != null) {
            int others = selectedParticipantIds.size();
            selectedParticipantsLabel.setText(
                    "Seleccionados: " + others
                            + " + organizador = " + (others + 1));
        }
    }

    private void updateFacilitySelection() {

        if (participantsPanel == null) {
            return;
        }

        Facility facility =
                (Facility) facilityCombo.getSelectedItem();

        boolean group = isGroupFacility(facility);

        participantsPanel.setVisible(group);
        selectedParticipantIds.clear();
        filterParticipants();

        if (facility == null) {

            infoLabel.setText(
                    "No hay instalación seleccionada."
            );

        } else if (group) {

            int minimum = facility.getType() == FacilityType.PADEL
                    ? 2
                    : 14;

            int maximum = facility.getType() == FacilityType.PADEL
                    ? Math.min(4, facility.getCapacity())
                    : Math.min(32, facility.getCapacity());

            infoLabel.setText(
                    "Grupal y exclusiva: de " + minimum
                            + " a " + maximum + " socios."
            );

        } else {

            infoLabel.setText(
                    "Individual: se permite compartir horario "
                            + "hasta completar el aforo."
            );
        }

        participantsPanel.revalidate();
        participantsPanel.repaint();
    }

    private boolean isGroupFacility(Facility facility) {

        return facility != null
                && (facility.getType() == FacilityType.PADEL
                || facility.getType() == FacilityType.FOOTBALL);
    }

    private List<Integer> getParticipantIds() {

        if (member == null || member.getId() == null) {
            throw new IllegalArgumentException(
                    "No hay un socio seleccionado."
            );
        }

        List<Integer> ids = new ArrayList<>();

        // Include the current member automatically
        ids.add(member.getId());

        if (isGroupFacility(
                (Facility) facilityCombo.getSelectedItem())) {

            // Incluir tambien los socios seleccionados que estan
            // ocultos por el texto de busqueda.
            ids.addAll(selectedParticipantIds);
        }

        return ids;
    }

    private LocalDateTime getRequestedStart() {

        try {
            dateSpinner.commitEdit();
        } catch (ParseException e) {
            throw new IllegalArgumentException(
                    "La fecha introducida no es válida.", e
            );
        }

        Date selectedDate = (Date) dateSpinner.getValue();

        LocalDate localDate =
                Instant.ofEpochMilli(selectedDate.getTime())
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate();

        Object rawTime = timeCombo.getEditor().getItem();

        String selectedTime = rawTime == null
                ? ""
                : rawTime.toString().trim();

        if (selectedTime.isBlank()) {
            throw new IllegalArgumentException(
                    "Selecciona una hora."
            );
        }

        LocalTime localTime;

        try {
            localTime = LocalTime.parse(selectedTime);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(
                    "Introduce una hora válida con formato HH:mm.", e
            );
        }

        LocalDateTime start =
                LocalDateTime.of(localDate, localTime);

        if (start.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "La fecha y hora deben ser futuras."
            );
        }

        if (start.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new IllegalArgumentException(
                    "El club no admite reservas los domingos."
            );
        }

        return start;
    }

    private int getDurationHours() {

        Integer duration =
                (Integer) durationCombo.getSelectedItem();

        if (duration == null || duration <= 0) {
            throw new IllegalArgumentException(
                    "Selecciona una duración válida."
            );
        }

        return duration;
    }

    private void checkOpeningHours(
            LocalDateTime start,
            int duration) {

        LocalDateTime end = start.plusHours(duration);

        if (start.toLocalTime().isBefore(LocalTime.of(8, 0))
                || !start.toLocalDate().equals(end.toLocalDate())
                || end.toLocalTime().isAfter(LocalTime.of(20, 0))) {

            throw new IllegalArgumentException(
                    "El horario debe estar entre las 08:00 y las 20:00."
            );
        }
    }

    private void checkReservation() {

        invalidateCheck();

        try {

            Facility facility =
                    (Facility) facilityCombo.getSelectedItem();

            if (facility == null) {
                throw new IllegalArgumentException(
                        "Selecciona una instalación."
                );
            }

            LocalDateTime start = getRequestedStart();
            int duration = getDurationHours();

            checkOpeningHours(start, duration);

            List<Integer> participants = getParticipantIds();

            int minimum = facility.getType() == FacilityType.PADEL
                    ? 2
                    : facility.getType() == FacilityType.FOOTBALL
                    ? 14
                    : 1;

            int maximum = facility.getType() == FacilityType.PADEL
                    ? Math.min(4, facility.getCapacity())
                    : facility.getType() == FacilityType.FOOTBALL
                    ? Math.min(32, facility.getCapacity())
                    : 1;

            if (participants.size() < minimum
                    || participants.size() > maximum) {

                throw new IllegalArgumentException(
                        "Número de participantes no permitido "
                                + "para esta instalación."
                );
            }

            // Check the selected time slot
            if (!reservationService.isTimeSlotFree(
                    facility.getId(),
                    start,
                    duration)) {

                resultLabel.setText(
                        "El horario seleccionado está ocupado."
                );

                return;
            }

            // Check the two-hour limit for every participant
            if (!reservationService.checkReservationTimeLimit(
                    facility.getId(),
                    start,
                    duration,
                    participants)) {

                resultLabel.setText(
                        "Algún participante supera las 2 h en 24 h "
                                + "o tiene otra reserva solapada."
                );

                return;
            }

            // Check every participant's vouchers
            if (!reservationService.checkReservationVouchers(
                    facility.getId(),
                    participants)) {

                resultLabel.setText(
                        "Algún participante no tiene bono disponible."
                );

                return;
            }

            resultLabel.setText(
                    "Horario y bonos correctos. "
                            + "Se validará todo al confirmar."
            );

            reserveButton.setEnabled(true);

        } catch (Exception e) {

            showError(
                    "No se ha podido comprobar la reserva.",
                    e
            );
        }
    }

    private void createReservation() {

        if (!reserveButton.isEnabled()) {
            return;
        }

        try {

            Facility facility =
                    (Facility) facilityCombo.getSelectedItem();

            LocalDateTime start = getRequestedStart();
            int duration = getDurationHours();

            checkOpeningHours(start, duration);

            List<Integer> participants = getParticipantIds();

            int answer = JOptionPane.showConfirmDialog(
                    hostPanel.getParentWindow(),
                    "¿Confirmar la reserva de "
                            + facility.getName()
                            + " para "
                            + participants.size()
                            + " socio(s)?\n"
                            + "Inicio: "
                            + start
                            + "\n"
                            + "Duración: "
                            + duration
                            + " hora(s)\n"
                            + "Se consumirá un uso de bono por participante.",
                    TITLE,
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );

            if (answer != JOptionPane.YES_OPTION) {
                return;
            }

            reserveButton.setEnabled(false);
            checkButton.setEnabled(false);

            // Save the reservation and consume vouchers
            int reservationId =
                    reservationService.createReservation(
                            facility.getId(),
                            start,
                            duration,
                            participants
                    );

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "Reserva registrada. Identificador: "
                            + reservationId,
                    TITLE,
                    JOptionPane.INFORMATION_MESSAGE
            );

            selectedParticipantIds.clear();
            filterParticipants();
            invalidateCheck();

        } catch (Exception e) {

            invalidateCheck();

            showError(
                    "No se ha podido registrar la reserva.",
                    e
            );

        } finally {

            checkButton.setEnabled(
                    member != null
                            && facilityCombo.getItemCount() > 0
            );
        }
    }

    private void invalidateCheck() {

        if (reserveButton != null) {
            reserveButton.setEnabled(false);
        }

        if (resultLabel != null) {
            resultLabel.setText(
                    "Comprueba el horario y los bonos antes de reservar."
            );
        }
    }

    private void showError(String message, Exception e) {

        JOptionPane.showMessageDialog(
                hostPanel.getParentWindow(),
                message + "\n" + e.getMessage(),
                TITLE,
                JOptionPane.ERROR_MESSAGE
        );
    }
}
