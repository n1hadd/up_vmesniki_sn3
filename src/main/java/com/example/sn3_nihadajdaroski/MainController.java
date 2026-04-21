package com.example.sn3_nihadajdaroski;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MainController {

    /* =========================
       Responsive layout fields
       ========================= */
    @FXML private GridPane gridWide;
    @FXML private ScrollPane scrollNarrow;
    @FXML private StackPane responsiveRoot;

    private boolean isNarrow = false;
    private final PauseTransition debounce = new PauseTransition(Duration.millis(80));
    private static final double NARROW_THRESHOLD = 1140;

    /* =========================
       Menu items
       ========================= */
    @FXML private MenuItem miOpen;
    @FXML private MenuItem miSave;
    @FXML private MenuItem miExit;
    @FXML private MenuItem miClear;
    @FXML private MenuItem miAuthor;

    /* =========================
       Status bar
       ========================= */
    @FXML private Label lblStatus;

    /* =========================
       Payment overlay
       ========================= */
    @FXML private StackPane paymentOverlay;
    @FXML private VBox paymentContainer;

    /* =========================
       WIDE controls
       ========================= */
    @FXML private ComboBox<String> cbDestination;
    @FXML private DatePicker dpFrom;
    @FXML private DatePicker dpTo;
    @FXML private TextField tfSpecialRequests;

    @FXML private Spinner<Integer> spAdults;
    @FXML private Spinner<Integer> spTeens;
    @FXML private Spinner<Integer> spKids;

    @FXML private TextField tfCustName;
    @FXML private TextField tfCustSurname;
    @FXML private TextField tfCustStreet;
    @FXML private TextField tfCustHouseNo;
    @FXML private TextField tfCustCity;
    @FXML private TextField tfCustZip;
    @FXML private ComboBox<String> cbCustCountry;
    @FXML private DatePicker dpCustBirth;

    @FXML private ListView<Passenger> lvPassengers;

    @FXML private Button btnConfirm;
    @FXML private Button btnClear;
    @FXML private Button btnAddPassenger;
    @FXML private Button btnExit;

    // Accommodation (wide)
    @FXML private ToggleButton tbAccRoom;
    @FXML private ToggleButton tbAccApartment;
    @FXML private ToggleButton tbAccMobile;
    @FXML private ToggleButton tbAccHouse;
    @FXML private ToggleButton tbAccGlamping;

    // Transport (wide)
    @FXML private ToggleButton tbTrPlane;
    @FXML private ToggleButton tbTrTrain;
    @FXML private ToggleButton tbTrBus;
    @FXML private ToggleButton tbTrBike;
    @FXML private ToggleButton tbTrCar;

    // Requirements (wide)
    @FXML private TilePane tpRequirementsWide;

    /* =========================
       NARROW controls
       ========================= */
    @FXML private ComboBox<String> cbDestinationN;
    @FXML private DatePicker dpFromN;
    @FXML private DatePicker dpToN;
    @FXML private TextField tfSpecialRequestsN;

    @FXML private Spinner<Integer> spAdultsN;
    @FXML private Spinner<Integer> spTeensN;
    @FXML private Spinner<Integer> spKidsN;

    @FXML private TextField tfCustNameN;
    @FXML private TextField tfCustSurnameN;
    @FXML private TextField tfCustStreetN;
    @FXML private TextField tfCustHouseNoN;
    @FXML private TextField tfCustCityN;
    @FXML private TextField tfCustZipN;
    @FXML private ComboBox<String> cbCustCountryN;
    @FXML private DatePicker dpCustBirthN;

    @FXML private ListView<Passenger> lvPassengersN;
    @FXML private Button btnAddPassengerN;

    @FXML private Button btnConfirmNarrow;
    @FXML private Button btnClearN;
    @FXML private Button btnSimplifyN;

    // Accommodation (narrow)
    @FXML private ToggleButton tbAccRoomN;
    @FXML private ToggleButton tbAccApartmentN;
    @FXML private ToggleButton tbAccMobileN;
    @FXML private ToggleButton tbAccHouseN;
    @FXML private ToggleButton tbAccGlampingN;

    // Transport (narrow)
    @FXML private ToggleButton tbTrPlaneN;
    @FXML private ToggleButton tbTrTrainN;
    @FXML private ToggleButton tbTrBusN;
    @FXML private ToggleButton tbTrBikeN;
    @FXML private ToggleButton tbTrCarN;

    // Requirements (narrow)
    @FXML private TilePane tpRequirementsNarrow;

    /* =========================
       Passenger model (improved)
       ========================= */
    public enum PassengerType { ODRASLI, MLADOSTNIKI, OTROCI }

    public record Passenger(String firstName, String lastName, PassengerType type, int age, String note) {
        @Override public String toString() {
            String base = firstName + " " + lastName + " (" + type + ", " + age + " let)";
            return (note == null || note.isBlank()) ? base : base + " – " + note;
        }
    }

    /* =========================
       Data
       ========================= */
    private final ObservableList<Passenger> passengers = FXCollections.observableArrayList();

    private final ToggleGroup accommodationWideGroup = new ToggleGroup();
    private final ToggleGroup transportWideGroup = new ToggleGroup();
    private final ToggleGroup accommodationNarrowGroup = new ToggleGroup();
    private final ToggleGroup transportNarrowGroup = new ToggleGroup();

    private ReservationSummary lastSummary;

    /* =========================
       Passenger age rules (NEW)
       ========================= */
    private static final int MIN_ADULT_AGE = 18;
    private static final int MIN_TEEN_AGE = 7;
    private static final int MAX_TEEN_AGE = 17;
    private static final int MAX_KID_AGE = 6;

    /* =========================
       Validation styling
       ========================= */
    private static final String INVALID_CLASS = "invalid";

    @FXML
    public void initialize() {
        setupResponsiveSwitching();
        setupMenuHandlers();

        setupFormDefaultsWide();
        setupFormDefaultsNarrow();

        setupPassengersLists();

        setupToggleGroups();
        setupRequirementsStatusListeners();

        setupButtonHandlersWide();
        setupButtonHandlersNarrow();

        setupStatusListenersWide();
        setupStatusListenersNarrow();

        setupGlobalShortcuts();

        // make DatePicker non-editable (your original)
        if (dpFrom != null) dpFrom.setEditable(false);
        if (dpTo != null) dpTo.setEditable(false);
        if (dpFromN != null) dpFromN.setEditable(false);
        if (dpToN != null) dpToN.setEditable(false);
        if (dpCustBirth != null) dpCustBirth.setEditable(false);
        if (dpCustBirthN != null) dpCustBirthN.setEditable(false);

        // IMPORTANT: initial apply + sync after UI is ready
        Platform.runLater(this::applyResponsiveLayoutNow);

        setStatus("Pripravljen");
    }

    /* =========================
       Active-control getters
       ========================= */
    private ComboBox<String> dest() { return isNarrow ? cbDestinationN : cbDestination; }
    private DatePicker from() { return isNarrow ? dpFromN : dpFrom; }
    private DatePicker to() { return isNarrow ? dpToN : dpTo; }
    private TextField specialText() { return isNarrow ? tfSpecialRequestsN : tfSpecialRequests; }

    private Spinner<Integer> adults() { return isNarrow ? spAdultsN : spAdults; }
    private Spinner<Integer> teens()  { return isNarrow ? spTeensN  : spTeens; }
    private Spinner<Integer> kids()   { return isNarrow ? spKidsN   : spKids; }

    private TextField custName() { return isNarrow ? tfCustNameN : tfCustName; }
    private TextField custSurname() { return isNarrow ? tfCustSurnameN : tfCustSurname; }
    private TextField custStreet() { return isNarrow ? tfCustStreetN : tfCustStreet; }
    private TextField custHouseNo() { return isNarrow ? tfCustHouseNoN : tfCustHouseNo; }
    private TextField custCity() { return isNarrow ? tfCustCityN : tfCustCity; }
    private TextField custZip() { return isNarrow ? tfCustZipN : tfCustZip; }
    private ComboBox<String> custCountry() { return isNarrow ? cbCustCountryN : cbCustCountry; }
    private DatePicker custBirth() { return isNarrow ? dpCustBirthN : dpCustBirth; }

    private ToggleGroup accGroup() { return isNarrow ? accommodationNarrowGroup : accommodationWideGroup; }
    private ToggleGroup trGroup()  { return isNarrow ? transportNarrowGroup : transportWideGroup; }

    private TilePane reqPane() { return isNarrow ? tpRequirementsNarrow : tpRequirementsWide; }

    /* =========================
       Status helper
       ========================= */
    private void setStatus(String msg) {
        if (lblStatus != null) lblStatus.setText("Status: " + msg);
        System.out.println("[STATUS] " + msg);
    }

    /* =========================
       Responsive wide/narrow + sync (FIXED)
       ========================= */
    private void setupResponsiveSwitching() {
        Runnable applyLayoutDebounced = () -> {
            debounce.stop();
            debounce.setOnFinished(e -> applyResponsiveLayoutNow());
            debounce.playFromStart();
        };

        if (responsiveRoot != null) {
            responsiveRoot.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene == null) return;

                newScene.widthProperty().addListener((o, oldW, newW) -> applyLayoutDebounced.run());
                newScene.heightProperty().addListener((o, oldH, newH) -> applyLayoutDebounced.run());

                Platform.runLater(this::applyResponsiveLayoutNow);
            });
        }
    }

    /** Applies layout AND ensures data sync is not skipped. */
    private void applyResponsiveLayoutNow() {
        Scene scene = responsiveRoot != null ? responsiveRoot.getScene() : null;
        if (scene == null) return;

        boolean narrowNow = scene.getWidth() < NARROW_THRESHOLD;

        boolean wasNarrow = isNarrow;
        boolean changed = (narrowNow != isNarrow);
        isNarrow = narrowNow;

        if (gridWide != null) {
            gridWide.setVisible(!isNarrow);
            gridWide.setManaged(!isNarrow);
        }
        if (scrollNarrow != null) {
            scrollNarrow.setVisible(isNarrow);
            scrollNarrow.setManaged(isNarrow);
        }

        if (changed) {
            if (!wasNarrow && isNarrow) syncWideToNarrow();
            else if (wasNarrow && !isNarrow) syncNarrowToWide();
        } else {
            if (isNarrow) syncNarrowToWide();
            else syncWideToNarrow();
        }
    }

    private void syncWideToNarrow() {
        if (cbDestinationN != null && cbDestination != null) cbDestinationN.setValue(cbDestination.getValue());
        if (dpFromN != null && dpFrom != null) dpFromN.setValue(dpFrom.getValue());
        if (dpToN != null && dpTo != null) dpToN.setValue(dpTo.getValue());
        if (tfSpecialRequestsN != null && tfSpecialRequests != null) tfSpecialRequestsN.setText(tfSpecialRequests.getText());

        if (spAdultsN != null && spAdults != null) spAdultsN.getValueFactory().setValue(spAdults.getValue());
        if (spTeensN != null && spTeens != null) spTeensN.getValueFactory().setValue(spTeens.getValue());
        if (spKidsN != null && spKids != null) spKidsN.getValueFactory().setValue(spKids.getValue());

        if (tfCustNameN != null && tfCustName != null) tfCustNameN.setText(tfCustName.getText());
        if (tfCustSurnameN != null && tfCustSurname != null) tfCustSurnameN.setText(tfCustSurname.getText());
        if (tfCustStreetN != null && tfCustStreet != null) tfCustStreetN.setText(tfCustStreet.getText());
        if (tfCustHouseNoN != null && tfCustHouseNo != null) tfCustHouseNoN.setText(tfCustHouseNo.getText());
        if (tfCustCityN != null && tfCustCity != null) tfCustCityN.setText(tfCustCity.getText());
        if (tfCustZipN != null && tfCustZip != null) tfCustZipN.setText(tfCustZip.getText());
        if (cbCustCountryN != null && cbCustCountry != null) cbCustCountryN.setValue(cbCustCountry.getValue());
        if (dpCustBirthN != null && dpCustBirth != null) dpCustBirthN.setValue(dpCustBirth.getValue());

        selectToggleByText(accommodationNarrowGroup, getSelectedToggleText(accommodationWideGroup));
        selectToggleByText(transportNarrowGroup, getSelectedToggleText(transportWideGroup));

        copyRequirementSelections(tpRequirementsWide, tpRequirementsNarrow);
    }

    private void syncNarrowToWide() {
        if (cbDestination != null && cbDestinationN != null) cbDestination.setValue(cbDestinationN.getValue());
        if (dpFrom != null && dpFromN != null) dpFrom.setValue(dpFromN.getValue());
        if (dpTo != null && dpToN != null) dpTo.setValue(dpToN.getValue());
        if (tfSpecialRequests != null && tfSpecialRequestsN != null) tfSpecialRequests.setText(tfSpecialRequestsN.getText());

        if (spAdults != null && spAdultsN != null) spAdults.getValueFactory().setValue(spAdultsN.getValue());
        if (spTeens != null && spTeensN != null) spTeens.getValueFactory().setValue(spTeensN.getValue());
        if (spKids != null && spKidsN != null) spKids.getValueFactory().setValue(spKidsN.getValue());

        if (tfCustName != null && tfCustNameN != null) tfCustName.setText(tfCustNameN.getText());
        if (tfCustSurname != null && tfCustSurnameN != null) tfCustSurname.setText(tfCustSurnameN.getText());
        if (tfCustStreet != null && tfCustStreetN != null) tfCustStreet.setText(tfCustStreetN.getText());
        if (tfCustHouseNo != null && tfCustHouseNoN != null) tfCustHouseNo.setText(tfCustHouseNoN.getText());
        if (tfCustCity != null && tfCustCityN != null) tfCustCity.setText(tfCustCityN.getText());
        if (tfCustZip != null && tfCustZipN != null) tfCustZip.setText(tfCustZipN.getText());
        if (cbCustCountry != null && cbCustCountryN != null) cbCustCountry.setValue(cbCustCountryN.getValue());
        if (dpCustBirth != null && dpCustBirthN != null) dpCustBirth.setValue(dpCustBirthN.getValue());

        selectToggleByText(accommodationWideGroup, getSelectedToggleText(accommodationNarrowGroup));
        selectToggleByText(transportWideGroup, getSelectedToggleText(transportNarrowGroup));

        copyRequirementSelections(tpRequirementsNarrow, tpRequirementsWide);
    }

    private String getSelectedToggleText(ToggleGroup g) {
        if (g == null || g.getSelectedToggle() == null) return null;
        if (g.getSelectedToggle() instanceof ToggleButton tb) return tb.getText();
        return null;
    }

    private void selectToggleByText(ToggleGroup g, String text) {
        if (g == null) return;
        g.selectToggle(null);
        if (text == null) return;

        for (Toggle t : g.getToggles()) {
            if (t instanceof ToggleButton tb && text.equals(tb.getText())) {
                g.selectToggle(tb);
                return;
            }
        }
    }

    private void copyRequirementSelections(TilePane fromPane, TilePane toPane) {
        if (fromPane == null || toPane == null) return;

        List<String> selected = new ArrayList<>();
        fromPane.lookupAll(".toggle-button").forEach(n -> {
            if (n instanceof ToggleButton tb && tb.isSelected()) selected.add(tb.getText());
        });

        toPane.lookupAll(".toggle-button").forEach(n -> {
            if (n instanceof ToggleButton tb) tb.setSelected(selected.contains(tb.getText()));
        });
    }

    /* =========================
       Menu handlers
       ========================= */
    private void setupMenuHandlers() {
        if (miClear != null) miClear.setOnAction(e -> resetForm(true));
        if (miSave != null) miSave.setOnAction(e -> saveToFile());
        if (miExit != null) miExit.setOnAction(e -> Platform.exit());
        if (miOpen != null) miOpen.setOnAction(e -> openFromFile());

        if (miAuthor != null) {
            miAuthor.setOnAction(e -> {
                Alert a = new Alert(Alert.AlertType.INFORMATION);
                a.setTitle("O aplikaciji");
                a.setHeaderText("Aplikacija za rezervacije potovanja (šolski projekt)");
                a.setContentText(
                        "Avtor: Nihad Ajdaroski\n" +
                                "Predmet: Uporabniški Vmesniki\n" +
                                "2. letnik, FRI\n\n" +
                                "Opis:\n" +
                                "Aplikacija omogoča vnos podatkov o rezervaciji (destinacija, datumi, potniki), " +
                                "izbiro nastanitve in prevoza ter dodatnih zahtev. Na koncu simulira plačilo " +
                                "in pripravi povzetek rezervacije.\n\n" +
                                "Funkcionalnosti:\n" +
                                "• Responsive prikaz (wide/narrow)\n" +
                                "• Validacija vnosa z označevanjem napak\n" +
                                "• Izračun cene (demo)\n" +
                                "• Shrani v datoteko (.txt)\n" +
                                "• Simulacija plačila\n\n" +
                                "Opomba:\n" +
                                "Gre za demonstracijsko (šolsko) aplikacijo – podatki in plačilo niso realni."
                );
                a.showAndWait();
                setStatus("Odprto: O aplikaciji");
            });
        }
    }

    /* =========================
       Defaults (wide/narrow)
       ========================= */
    private void setupFormDefaultsWide() {
        if (cbDestination != null && cbDestination.getItems().isEmpty()) {
            cbDestination.getItems().setAll(
                    "Hrvaška – Dalmacija",
                    "Italija – Rim",
                    "Grčija – Kreta",
                    "Španija – Barcelona",
                    "Slovenija – Bled"
            );
        }

        if (cbCustCountry != null && cbCustCountry.getItems().isEmpty()) {
            cbCustCountry.getItems().setAll("Slovenija", "Hrvaška", "Avstrija", "Italija", "Nemčija");
        }

        if (spAdults != null) spAdults.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 20, 1));
        if (spTeens != null)  spTeens.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 20, 0));
        if (spKids != null)   spKids.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 20, 0));

        if (dpFrom != null && dpTo != null) {
            dpFrom.valueProperty().addListener((obs, o, n) -> {
                LocalDate toV = dpTo.getValue();
                if (n != null && toV != null && toV.isBefore(n)) dpTo.setValue(n);
            });
        }
    }

    private void setupFormDefaultsNarrow() {
        if (cbDestinationN != null && cbDestinationN.getItems().isEmpty()) {
            cbDestinationN.getItems().setAll(
                    "Hrvaška – Dalmacija",
                    "Italija – Rim",
                    "Grčija – Kreta",
                    "Španija – Barcelona",
                    "Slovenija – Bled"
            );
        }

        if (cbCustCountryN != null && cbCustCountryN.getItems().isEmpty()) {
            cbCustCountryN.getItems().setAll("Slovenija", "Hrvaška", "Avstrija", "Italija", "Nemčija");
        }

        if (spAdultsN != null) spAdultsN.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 20, 1));
        if (spTeensN != null)  spTeensN.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 20, 0));
        if (spKidsN != null)   spKidsN.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 20, 0));

        if (dpFromN != null && dpToN != null) {
            dpFromN.valueProperty().addListener((obs, o, n) -> {
                LocalDate toV = dpToN.getValue();
                if (n != null && toV != null && toV.isBefore(n)) dpToN.setValue(n);
            });
        }
    }

    private void setupPassengersLists() {
        if (lvPassengers != null) lvPassengers.setItems(passengers);
        if (lvPassengersN != null) lvPassengersN.setItems(passengers);
    }

    /* =========================
       ToggleGroups (wide + narrow)
       ========================= */
    private void setupToggleGroups() {
        // Wide accommodation
        addToGroup(accommodationWideGroup, tbAccRoom, "Nastanitev: Soba");
        addToGroup(accommodationWideGroup, tbAccApartment, "Nastanitev: Apartma");
        addToGroup(accommodationWideGroup, tbAccMobile, "Nastanitev: Mobilna hiška");
        addToGroup(accommodationWideGroup, tbAccHouse, "Nastanitev: Hiša");
        addToGroup(accommodationWideGroup, tbAccGlamping, "Nastanitev: Glamping šotor");

        // Wide transport
        addToGroup(transportWideGroup, tbTrPlane, "Prevoz: Letalo");
        addToGroup(transportWideGroup, tbTrTrain, "Prevoz: Vlak");
        addToGroup(transportWideGroup, tbTrBus, "Prevoz: Avtobus");
        addToGroup(transportWideGroup, tbTrBike, "Prevoz: Kolo");
        addToGroup(transportWideGroup, tbTrCar, "Prevoz: Lasten prevoz");

        // Narrow accommodation
        addToGroup(accommodationNarrowGroup, tbAccRoomN, "Nastanitev (N): Soba");
        addToGroup(accommodationNarrowGroup, tbAccApartmentN, "Nastanitev (N): Apartma");
        addToGroup(accommodationNarrowGroup, tbAccMobileN, "Nastanitev (N): Mobilna hiška");
        addToGroup(accommodationNarrowGroup, tbAccHouseN, "Nastanitev (N): Hiša");
        addToGroup(accommodationNarrowGroup, tbAccGlampingN, "Nastanitev (N): Glamping šotor");

        // Narrow transport
        addToGroup(transportNarrowGroup, tbTrPlaneN, "Prevoz (N): Letalo");
        addToGroup(transportNarrowGroup, tbTrTrainN, "Prevoz (N): Vlak");
        addToGroup(transportNarrowGroup, tbTrBusN, "Prevoz (N): Avtobus");
        addToGroup(transportNarrowGroup, tbTrBikeN, "Prevoz (N): Kolo");
        addToGroup(transportNarrowGroup, tbTrCarN, "Prevoz (N): Lasten prevoz");
    }

    private void addToGroup(ToggleGroup group, ToggleButton btn, String statusText) {
        if (btn == null) return;
        btn.setToggleGroup(group);
        btn.selectedProperty().addListener((obs, was, isSel) -> { if (isSel) setStatus(statusText); });
    }

    private boolean hasAnyAccommodationButtons() {
        return !accommodationWideGroup.getToggles().isEmpty() || !accommodationNarrowGroup.getToggles().isEmpty();
    }

    private boolean hasAnyTransportButtons() {
        return !transportWideGroup.getToggles().isEmpty() || !transportNarrowGroup.getToggles().isEmpty();
    }

    private String getSelectedAccommodation() {
        Toggle t = accGroup().getSelectedToggle();
        if (t instanceof ToggleButton tb) return tb.getText();
        return null;
    }

    private String getSelectedTransport() {
        Toggle t = trGroup().getSelectedToggle();
        if (t instanceof ToggleButton tb) return normalizeTransportText(tb.getText());
        return null;
    }

    private String normalizeTransportText(String t) {
        if (t == null) return null;
        if (t.equalsIgnoreCase("train")) return "Vlak";
        return t;
    }

    /* =========================
       Requirements (multi-select)
       ========================= */
    private void setupRequirementsStatusListeners() {
        addRequirementListeners(tpRequirementsWide, "Zahteva");
        addRequirementListeners(tpRequirementsNarrow, "Zahteva (N)");
    }

    private void addRequirementListeners(TilePane pane, String prefix) {
        if (pane == null) return;
        pane.lookupAll(".toggle-button").forEach(n -> {
            if (n instanceof ToggleButton tb) {
                tb.selectedProperty().addListener((obs, was, isSel) ->
                        setStatus(prefix + " " + (isSel ? "izbrana" : "odstranjena") + ": " + tb.getText()));
            }
        });
    }

    private List<String> getSelectedRequirements() {
        List<String> out = new ArrayList<>();
        TilePane pane = reqPane();
        if (pane == null) return out;

        pane.lookupAll(".toggle-button").forEach(n -> {
            if (n instanceof ToggleButton tb && tb.isSelected()) out.add(tb.getText());
        });
        return out;
    }

    private void resetRequirementsBoth() {
        resetAllRequirementToggles(tpRequirementsWide);
        resetAllRequirementToggles(tpRequirementsNarrow);
    }

    private void resetAllRequirementToggles(TilePane pane) {
        if (pane == null) return;
        pane.lookupAll(".toggle-button").forEach(n -> { if (n instanceof ToggleButton tb) tb.setSelected(false); });
    }

    private BigDecimal requirementsFee(long nights) {
        BigDecimal fee = BigDecimal.ZERO;
        for (String r : getSelectedRequirements()) {
            switch (r.toLowerCase()) {
                case "wifi" -> fee = fee.add(new BigDecimal("2.00").multiply(BigDecimal.valueOf(nights)));
                case "klima" -> fee = fee.add(new BigDecimal("3.00").multiply(BigDecimal.valueOf(nights)));
                case "parkirišče" -> fee = fee.add(new BigDecimal("1.50").multiply(BigDecimal.valueOf(nights)));
                case "hladilnik" -> fee = fee.add(new BigDecimal("1.00").multiply(BigDecimal.valueOf(nights)));
                case "elektrika" -> fee = fee.add(new BigDecimal("1.00").multiply(BigDecimal.valueOf(nights)));
                case "posteljnina" -> fee = fee.add(new BigDecimal("1.00").multiply(BigDecimal.valueOf(nights)));
                case "brisače" -> fee = fee.add(new BigDecimal("1.00").multiply(BigDecimal.valueOf(nights)));
                default -> fee = fee.add(new BigDecimal("0.50").multiply(BigDecimal.valueOf(nights)));
            }
        }
        return fee;
    }

    /* =========================
       Buttons (wide + narrow)
       ========================= */
    private void setupButtonHandlersWide() {
        if (btnConfirm != null) btnConfirm.setOnAction(e -> onConfirmReservation());
        if (btnClear != null) btnClear.setOnAction(e -> resetForm(true));
        if (btnExit != null) btnExit.setOnAction(e -> Platform.exit());
        if (btnAddPassenger != null) btnAddPassenger.setOnAction(e -> addPassengerDialog());
    }

    private void setupButtonHandlersNarrow() {
        if (btnConfirmNarrow != null) btnConfirmNarrow.setOnAction(e -> onConfirmReservation());
        if (btnClearN != null) btnClearN.setOnAction(e -> resetForm(true));
        if (btnAddPassengerN != null) btnAddPassengerN.setOnAction(e -> addPassengerDialog());

        if (btnSimplifyN != null) {
            btnSimplifyN.setOnAction(e -> {
                if (custName() != null && custName().getText().isBlank()) custName().setText("Janez");
                if (custSurname() != null && custSurname().getText().isBlank()) custSurname().setText("Novak");
                setStatus("Poenostavi podatke (demo)");
            });
        }
    }

    private void setupGlobalShortcuts() {
        if (responsiveRoot == null) return;

        responsiveRoot.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene == null) return;
            scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                if (e.getCode() == KeyCode.ESCAPE && isPaymentOpen()) {
                    closePaymentPopup();
                    setStatus("Plačilo zaprto (ESC)");
                    e.consume();
                }
            });
        });
    }

    /* =========================
       Status listeners (wide/narrow)
       ========================= */
    private void setupStatusListenersWide() {
        setupStatusListenersCommon(cbDestination, dpFrom, dpTo, spAdults, spTeens, spKids);
    }

    private void setupStatusListenersNarrow() {
        setupStatusListenersCommon(cbDestinationN, dpFromN, dpToN, spAdultsN, spTeensN, spKidsN);
    }

    private void setupStatusListenersCommon(ComboBox<String> cb, DatePicker f, DatePicker t,
                                            Spinner<Integer> a, Spinner<Integer> te, Spinner<Integer> k) {
        if (cb != null) cb.valueProperty().addListener((o, oldV, newV) -> { if (newV != null) setStatus("Izbrana destinacija: " + newV); });
        if (f != null) f.valueProperty().addListener((o, oldV, newV) -> { if (newV != null) setStatus("Datum OD: " + newV); });
        if (t != null) t.valueProperty().addListener((o, oldV, newV) -> { if (newV != null) setStatus("Datum DO: " + newV); });

        if (a != null) a.valueProperty().addListener((o, oldV, newV) -> setStatus("Odrasli: " + newV));
        if (te != null) te.valueProperty().addListener((o, oldV, newV) -> setStatus("Mladostniki: " + newV));
        if (k != null) k.valueProperty().addListener((o, oldV, newV) -> setStatus("Otroci: " + newV));
    }

    /* =========================
       Validation styling helpers
       ========================= */
    private void markInvalid(Control c) {
        if (c == null) return;
        if (!c.getStyleClass().contains(INVALID_CLASS)) c.getStyleClass().add(INVALID_CLASS);
    }

    private void clearInvalid(Control c) {
        if (c == null) return;
        c.getStyleClass().remove(INVALID_CLASS);
    }

    private void clearValidationStylesBoth() {
        clearValidationStylesSet(cbDestination, dpFrom, dpTo, spAdults, spTeens, spKids,
                tfCustName, tfCustSurname, tfCustStreet, tfCustHouseNo, tfCustCity, tfCustZip, cbCustCountry, dpCustBirth);

        clearValidationStylesSet(cbDestinationN, dpFromN, dpToN, spAdultsN, spTeensN, spKidsN,
                tfCustNameN, tfCustSurnameN, tfCustStreetN, tfCustHouseNoN, tfCustCityN, tfCustZipN, cbCustCountryN, dpCustBirthN);
    }

    private void clearValidationStylesSet(ComboBox<String> cb, DatePicker f, DatePicker t,
                                          Spinner<Integer> a, Spinner<Integer> te, Spinner<Integer> k,
                                          TextField name, TextField sur, TextField street, TextField house,
                                          TextField city, TextField zip, ComboBox<String> country, DatePicker birth) {
        clearInvalid(cb); clearInvalid(f); clearInvalid(t);
        clearInvalid(a); clearInvalid(te); clearInvalid(k);
        clearInvalid(name); clearInvalid(sur); clearInvalid(street); clearInvalid(house);
        clearInvalid(city); clearInvalid(zip); clearInvalid(country); clearInvalid(birth);
    }

    /* =========================
       Confirm / Validate / Payment
       ========================= */
    private void onConfirmReservation() {
        if (isNarrow) syncNarrowToWide(); else syncWideToNarrow();

        setStatus("Potrjevanje rezervacije...");

        List<String> errors = validateFormActive();
        if (!errors.isEmpty()) {
            showValidationErrors(errors);
            setStatus("Napaka vnosa (" + errors.size() + ")");
            return;
        }

        lastSummary = buildSummaryAndPriceActive();
        setStatus("Validacija OK. Odpiram plačilo...");
        openPaymentPopup(lastSummary);
    }

    private List<String> validateFormActive() {
        clearValidationStylesBoth();
        List<String> errors = new ArrayList<>();

        ComboBox<String> cb = dest();
        DatePicker f = from();
        DatePicker t = to();

        if (cb == null || cb.getValue() == null || cb.getValue().isBlank()) {
            errors.add("Izberi destinacijo.");
            markInvalid(cb);
        }

        LocalDate fromV = f != null ? f.getValue() : null;
        LocalDate toV = t != null ? t.getValue() : null;

        if (fromV == null) { errors.add("Izberi datum 'Od'."); markInvalid(f); }
        if (toV == null)   { errors.add("Izberi datum 'Do'."); markInvalid(t); }

        if (fromV != null && toV != null && toV.isBefore(fromV)) {
            errors.add("Datum 'Do' ne sme biti pred datumom 'Od'.");
            markInvalid(f); markInvalid(t);
        }
        if (fromV != null && toV != null && ChronoUnit.DAYS.between(fromV, toV) < 1) {
            errors.add("Rezervacija mora trajati vsaj 1 noč (datum 'Do' naj bo vsaj naslednji dan).");
            markInvalid(f); markInvalid(t);
        }

        Integer a = adults() != null ? adults().getValue() : null;
        Integer te = teens() != null ? teens().getValue() : 0;
        Integer ki = kids() != null ? kids().getValue() : 0;

        if (a == null || a < 1) { errors.add("Število odraslih mora biti vsaj 1."); markInvalid(adults()); }
        if (a != null && (a + te + ki) > 20) { errors.add("Skupno število oseb je lahko največ 20."); markInvalid(adults()); }

        if (hasAnyAccommodationButtons() && accGroup().getSelectedToggle() == null) errors.add("Izberi nastanitev.");
        if (hasAnyTransportButtons() && trGroup().getSelectedToggle() == null) errors.add("Izberi prevoz.");

        requireNotBlank(custName(), "Vnesi ime naročnika.", errors);
        requireNotBlank(custSurname(), "Vnesi priimek naročnika.", errors);
        requireNotBlank(custStreet(), "Vnesi ulico.", errors);
        requireNotBlank(custHouseNo(), "Vnesi hišno številko.", errors);
        requireNotBlank(custCity(), "Vnesi mesto.", errors);
        requireNotBlank(custZip(), "Vnesi poštno številko.", errors);

        TextField hnTf = custHouseNo();
        if (hnTf != null) {
            String hn = hnTf.getText().trim();
            if (!hn.isBlank() && !hn.matches("^[0-9]{1,4}[a-zA-Z]?$")) {
                errors.add("Hišna št. naj bo v obliki npr. 12 ali 12A.");
                markInvalid(hnTf);
            }
        }

        TextField zipTf = custZip();
        if (zipTf != null) {
            String zip = zipTf.getText() != null ? zipTf.getText().trim() : "";
            if (!zip.isBlank() && !zip.matches("^\\d{4}$")) {
                errors.add("Poštna številka mora biti v formatu 4 številk (npr. 1000).");
                markInvalid(zipTf);
            }
        }

        ComboBox<String> countryCb = custCountry();
        if (countryCb == null || countryCb.getValue() == null || countryCb.getValue().isBlank()) {
            errors.add("Izberi državo.");
            markInvalid(countryCb);
        }

        DatePicker birthDp = custBirth();
        if (birthDp == null || birthDp.getValue() == null) {
            errors.add("Izberi datum rojstva naročnika.");
            markInvalid(birthDp);
        } else {
            LocalDate birth = birthDp.getValue();
            if (birth.isAfter(LocalDate.now().minusYears(18))) {
                errors.add("Naročnik mora biti star vsaj 18 let (šolska validacija).");
                markInvalid(birthDp);
            }
        }

        int total = totalPeople();
        if (total > 0) {
            int maxAdditional = additionalAllowed();
            if (passengers.size() > maxAdditional) {
                errors.add("Dodali ste preveč dodatnih potnikov (" + passengers.size() + "). Največ je " + maxAdditional + " (naročnik je 1 oseba).");
            }
        }

        return errors;
    }

    private void requireNotBlank(TextField tf, String message, List<String> errors) {
        String t = (tf == null || tf.getText() == null) ? "" : tf.getText().trim();
        if (t.isBlank()) {
            errors.add(message);
            markInvalid(tf);
        }
    }

    private void showValidationErrors(List<String> errors) {
        new Alert(Alert.AlertType.WARNING,
                "Prosimo, popravi naslednje:\n• " + String.join("\n• ", errors)).showAndWait();
    }

    /* =========================
       Passenger quota helpers (existing)
       + age helpers (NEW)
       ========================= */
    private int totalPeople() {
        Spinner<Integer> a = adults();
        Spinner<Integer> t = teens();
        Spinner<Integer> k = kids();
        return (a != null ? a.getValue() : 0)
                + (t != null ? t.getValue() : 0)
                + (k != null ? k.getValue() : 0);
    }

    /** Naročnik se šteje kot 1 odrasla oseba. */
    private int additionalAllowed() {
        int total = totalPeople();
        return Math.max(0, total - 1);
    }

    private long countType(PassengerType type) {
        return passengers.stream().filter(p -> p.type() == type).count();
    }

    private int remainingByType(PassengerType type) {
        int adultsCount = adults() != null ? adults().getValue() : 0;
        int teensCount = teens() != null ? teens().getValue() : 0;
        int kidsCount = kids() != null ? kids().getValue() : 0;

        int quota = switch (type) {
            case ODRASLI -> Math.max(0, adultsCount - 1); // minus naročnik
            case MLADOSTNIKI -> teensCount;
            case OTROCI -> kidsCount;
        };
        return quota - (int) countType(type);
    }

    private boolean ageMatchesType(PassengerType type, int age) {
        if (type == null) return false;
        return switch (type) {
            case ODRASLI -> age >= MIN_ADULT_AGE;
            case MLADOSTNIKI -> age >= MIN_TEEN_AGE && age <= MAX_TEEN_AGE;
            case OTROCI -> age >= 0 && age <= MAX_KID_AGE;
        };
    }

    private SpinnerValueFactory.IntegerSpinnerValueFactory ageFactoryForType(PassengerType type) {
        if (type == null) return new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 120, 18);
        return switch (type) {
            case ODRASLI -> new SpinnerValueFactory.IntegerSpinnerValueFactory(MIN_ADULT_AGE, 120, MIN_ADULT_AGE);
            case MLADOSTNIKI -> new SpinnerValueFactory.IntegerSpinnerValueFactory(MIN_TEEN_AGE, MAX_TEEN_AGE, MAX_TEEN_AGE);
            case OTROCI -> new SpinnerValueFactory.IntegerSpinnerValueFactory(0, MAX_KID_AGE, Math.min(6, MAX_KID_AGE));
        };
    }

    /* =========================
       Price + summary (active layout)
       ========================= */
    private ReservationSummary buildSummaryAndPriceActive() {
        LocalDate fromV = from().getValue();
        LocalDate toV = to().getValue();

        long nights = Math.max(1, ChronoUnit.DAYS.between(fromV, toV));
        int adultsV = adults().getValue();
        int teensV = teens().getValue();
        int kidsV = kids().getValue();

        String destination = dest().getValue();
        String accommodation = getSelectedAccommodation();
        String transport = getSelectedTransport();

        List<String> req = getSelectedRequirements();
        BigDecimal reqFee = requirementsFee(nights);

        BigDecimal basePerNight = switch (destination) {
            case "Italija – Rim" -> new BigDecimal("120");
            case "Španija – Barcelona" -> new BigDecimal("140");
            case "Grčija – Kreta" -> new BigDecimal("110");
            case "Hrvaška – Dalmacija" -> new BigDecimal("90");
            default -> new BigDecimal("80");
        };

        BigDecimal peopleFactor =
                BigDecimal.valueOf(adultsV).multiply(new BigDecimal("1.00"))
                        .add(BigDecimal.valueOf(teensV).multiply(new BigDecimal("0.70")))
                        .add(BigDecimal.valueOf(kidsV).multiply(new BigDecimal("0.40")));

        BigDecimal accMult = new BigDecimal("1.00");
        if (accommodation != null) {
            accMult = switch (accommodation.toLowerCase()) {
                case "apartma" -> new BigDecimal("1.10");
                case "hiša" -> new BigDecimal("1.15");
                case "glamping šotor" -> new BigDecimal("1.08");
                case "mobilna hiška" -> new BigDecimal("1.05");
                default -> new BigDecimal("1.00");
            };
        }

        BigDecimal transportFee = BigDecimal.ZERO;
        if (transport != null) {
            transportFee = switch (transport) {
                case "Letalo" -> new BigDecimal("120.00");
                case "Vlak" -> new BigDecimal("55.00");
                case "Avtobus" -> new BigDecimal("35.00");
                case "Kolo" -> new BigDecimal("0.00");
                case "Lasten prevoz" -> new BigDecimal("15.00");
                default -> BigDecimal.ZERO;
            };
        }

        BigDecimal subtotal = basePerNight
                .multiply(BigDecimal.valueOf(nights))
                .multiply(accMult)
                .multiply(peopleFactor.max(new BigDecimal("1.00")));

        BigDecimal fee = new BigDecimal("9.90");
        BigDecimal discount = subtotal.compareTo(new BigDecimal("800")) > 0 ? new BigDecimal("25.00") : BigDecimal.ZERO;

        BigDecimal total = subtotal
                .add(fee)
                .add(transportFee)
                .add(reqFee)
                .subtract(discount)
                .setScale(2, RoundingMode.HALF_UP);

        String customer = safe(custName()) + " " + safe(custSurname());
        String specialText = specialText() != null ? specialText().getText().trim() : "";

        return new ReservationSummary(
                destination,
                fromV,
                toV,
                nights,
                adultsV, teensV, kidsV,
                accommodation,
                transport,
                customer.trim(),
                total,
                fee,
                discount,
                transportFee,
                req,
                reqFee,
                specialText
        );
    }

    private String safe(TextField tf) {
        return tf == null || tf.getText() == null ? "" : tf.getText().trim();
    }

    /* =========================
       Reset / Save / Passengers
       ========================= */
    private void resetForm(boolean showDialog) {
        clearValidationStylesBoth();

        if (cbDestination != null) cbDestination.getSelectionModel().clearSelection();
        if (dpFrom != null) dpFrom.setValue(null);
        if (dpTo != null) dpTo.setValue(null);
        if (tfSpecialRequests != null) tfSpecialRequests.clear();

        if (spAdults != null) spAdults.getValueFactory().setValue(1);
        if (spTeens != null) spTeens.getValueFactory().setValue(0);
        if (spKids != null) spKids.getValueFactory().setValue(0);

        clear(tfCustName); clear(tfCustSurname); clear(tfCustStreet); clear(tfCustHouseNo);
        clear(tfCustCity); clear(tfCustZip);
        if (cbCustCountry != null) cbCustCountry.getSelectionModel().clearSelection();
        if (dpCustBirth != null) dpCustBirth.setValue(null);

        if (cbDestinationN != null) cbDestinationN.getSelectionModel().clearSelection();
        if (dpFromN != null) dpFromN.setValue(null);
        if (dpToN != null) dpToN.setValue(null);
        if (tfSpecialRequestsN != null) tfSpecialRequestsN.clear();

        if (spAdultsN != null) spAdultsN.getValueFactory().setValue(1);
        if (spTeensN != null) spTeensN.getValueFactory().setValue(0);
        if (spKidsN != null) spKidsN.getValueFactory().setValue(0);

        clear(tfCustNameN); clear(tfCustSurnameN); clear(tfCustStreetN); clear(tfCustHouseNoN);
        clear(tfCustCityN); clear(tfCustZipN);
        if (cbCustCountryN != null) cbCustCountryN.getSelectionModel().clearSelection();
        if (dpCustBirthN != null) dpCustBirthN.setValue(null);

        passengers.clear();

        accommodationWideGroup.selectToggle(null);
        transportWideGroup.selectToggle(null);
        accommodationNarrowGroup.selectToggle(null);
        transportNarrowGroup.selectToggle(null);

        resetRequirementsBoth();

        setStatus("Ponastavljeno");
        if (showDialog) new Alert(Alert.AlertType.INFORMATION, "Vnosi so ponastavljeni.").showAndWait();
    }

    private void clear(TextField tf) { if (tf != null) tf.clear(); }

    private void saveToFile() {
        setStatus("Shranjevanje...");

        List<String> errors = validateFormActive();
        if (!errors.isEmpty()) {
            showValidationErrors(errors);
            setStatus("Shranjevanje neuspešno");
            return;
        }

        ReservationSummary s = buildSummaryAndPriceActive();

        FileChooser fc = new FileChooser();
        fc.setTitle("Shrani vnos");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text (*.txt)", "*.txt"));
        fc.setInitialFileName("rezervacija.txt");

        File file = fc.showSaveDialog(responsiveRoot != null ? responsiveRoot.getScene().getWindow() : null);
        if (file == null) { setStatus("Shranjevanje preklicano"); return; }

        try {
            Files.writeString(file.toPath(), buildReservationText(s), StandardCharsets.UTF_8);
            setStatus("Shranjeno: " + file.getName());
            new Alert(Alert.AlertType.INFORMATION, "Shranjeno v:\n" + file.getAbsolutePath()).showAndWait();
        } catch (IOException ex) {
            setStatus("Napaka pri shranjevanju");
            new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
        }
    }

    private String buildReservationText(ReservationSummary s) {
        DateTimeFormatter df = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        StringBuilder sb = new StringBuilder();

        sb.append("REZERVACIJA\n");
        sb.append("====================================\n");
        sb.append("Destinacija: ").append(s.destination()).append("\n");
        sb.append("Datum od: ").append(df.format(s.from())).append("\n");
        sb.append("Datum do: ").append(df.format(s.to())).append("\n");
        sb.append("Noči: ").append(s.nights()).append("\n");
        sb.append("Nastanitev: ").append(s.accommodation() != null ? s.accommodation() : "-").append("\n");
        sb.append("Prevoz: ").append(s.transport() != null ? s.transport() : "-").append("\n");
        sb.append("Posebne zahteve (izbira): ")
                .append(s.requirements() == null || s.requirements().isEmpty() ? "-" : String.join(", ", s.requirements()))
                .append("\n");
        if (s.specialRequestsText() != null && !s.specialRequestsText().isBlank()) {
            sb.append("Posebne zahteve (tekst): ").append(s.specialRequestsText()).append("\n");
        }
        sb.append("\n");

        sb.append("Osebe:\n");
        sb.append(" - Odrasli: ").append(s.adults()).append("\n");
        sb.append(" - Mladostniki: ").append(s.teens()).append("\n");
        sb.append(" - Otroci: ").append(s.kids()).append("\n\n");

        sb.append("Naročnik: ").append(s.customer()).append("\n\n");

        sb.append("Dodatni potniki:\n");
        if (passengers.isEmpty()) sb.append(" - (ni dodatnih potnikov)\n");
        else passengers.forEach(p -> sb.append(" - ").append(p).append("\n"));

        sb.append("\nCENA (demo):\n");
        sb.append(" - Administracija: ").append(formatEur(s.fee())).append("\n");
        sb.append(" - Prevoz: ").append(formatEur(s.transportFee())).append("\n");
        sb.append(" - Zahteve: ").append(formatEur(s.requirementsFee())).append("\n");
        sb.append(" - Popust: ").append(formatEur(s.discount())).append("\n");
        sb.append(" - Skupaj: ").append(formatEur(s.total())).append("\n");

        sb.append("\n====================================\n");
        sb.append("Shranjeno: ").append(LocalDate.now()).append("\n");
        return sb.toString();
    }

    private String formatEur(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP) + " €";
    }

    /* =========================
       Add passenger (FINAL: quota + age)
       ========================= */
    private void addPassengerDialog() {
        if (isNarrow) syncNarrowToWide(); else syncWideToNarrow();

        if (passengers.size() >= additionalAllowed()) {
            new Alert(Alert.AlertType.INFORMATION,
                    "Dodali ste že vse dodatne osebe.\n" +
                            "Skupno oseb: " + totalPeople() + "\n" +
                            "Naročnik: 1 oseba\n" +
                            "Dodatne osebe dovoljene: " + additionalAllowed()).showAndWait();
            return;
        }

        Dialog<Passenger> d = new Dialog<>();
        d.setTitle("Dodaj potnika");
        d.setHeaderText("Vnesi podatke o dodatni osebi");

        ButtonType addBtn = new ButtonType("Dodaj", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(addBtn, ButtonType.CANCEL);

        TextField tfName = new TextField();
        tfName.setPromptText("Ime");

        TextField tfSurname = new TextField();
        tfSurname.setPromptText("Priimek");

        ComboBox<PassengerType> cbType = new ComboBox<>();
        cbType.getItems().setAll(PassengerType.values());
        cbType.setValue(PassengerType.ODRASLI);

        Spinner<Integer> spAge = new Spinner<>();
        spAge.setEditable(true);

        TextField tfNote = new TextField();
        tfNote.setPromptText("Opomba (opcijsko)");

        Label lblQuota = new Label();

        Runnable refreshQuota = () -> {
            PassengerType t = cbType.getValue();
            int rem = remainingByType(t);
            lblQuota.setText("Preostalo za tip " + t + ": " + rem);
        };

        Runnable applyAgeRange = () -> spAge.setValueFactory(ageFactoryForType(cbType.getValue()));

        // init + listeners
        applyAgeRange.run();
        refreshQuota.run();
        cbType.valueProperty().addListener((o, ov, nv) -> {
            applyAgeRange.run();
            refreshQuota.run();
        });

        GridPane gp = new GridPane();
        gp.setHgap(10);
        gp.setVgap(10);
        gp.addRow(0, new Label("Ime:"), tfName);
        gp.addRow(1, new Label("Priimek:"), tfSurname);
        gp.addRow(2, new Label("Tip osebe:"), cbType);
        gp.addRow(3, new Label("Starost:"), spAge);
        gp.addRow(4, new Label("Opomba:"), tfNote);
        gp.add(lblQuota, 0, 5, 2, 1);

        d.getDialogPane().setContent(gp);

        Node addNode = d.getDialogPane().lookupButton(addBtn);
        addNode.setDisable(true);

        Runnable validate = () -> {
            boolean ok = !tfName.getText().trim().isBlank()
                    && !tfSurname.getText().trim().isBlank();
            addNode.setDisable(!ok);
        };
        tfName.textProperty().addListener((o, ov, nv) -> validate.run());
        tfSurname.textProperty().addListener((o, ov, nv) -> validate.run());
        validate.run();

        d.setResultConverter(bt -> {
            if (bt != addBtn) return null;

            PassengerType type = cbType.getValue();
            if (type == null) return null;

            if (remainingByType(type) <= 0) return null;

            int age = spAge.getValue();
            if (!ageMatchesType(type, age)) return null;

            return new Passenger(
                    tfName.getText().trim(),
                    tfSurname.getText().trim(),
                    type,
                    age,
                    tfNote.getText().trim()
            );
        });

        cbType.setMaxWidth(Double.MAX_VALUE);
        spAge.setMaxWidth(Double.MAX_VALUE);
        tfNote.setMaxWidth(Double.MAX_VALUE);
        tfName.setMaxWidth(Double.MAX_VALUE);
        tfSurname.setMaxWidth(Double.MAX_VALUE);

        ColumnConstraints c0 = new ColumnConstraints();
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        gp.getColumnConstraints().setAll(c0, c1);

        GridPane.setFillWidth(cbType, true);
        GridPane.setFillWidth(spAge, true);
        GridPane.setFillWidth(tfNote, true);
        GridPane.setFillWidth(tfName, true);
        GridPane.setFillWidth(tfSurname, true);

        Optional<Passenger> result = d.showAndWait();
        if (result.isEmpty()) return;

        Passenger p = result.get();
        if (p == null) {
            new Alert(Alert.AlertType.WARNING,
                    "Podatki niso veljavni (kvota za tip je polna ali starost ne ustreza izbranemu tipu).").showAndWait();
            return;
        }

        passengers.add(p);
        setStatus("Dodan potnik: " + p);
    }

    /* =========================
       Payment overlay
       ========================= */
    private boolean isPaymentOpen() {
        return paymentOverlay != null && paymentOverlay.isVisible();
    }

    private void openPaymentPopup(ReservationSummary summary) {
        if (paymentOverlay == null || paymentContainer == null) {
            new Alert(Alert.AlertType.ERROR, "Payment overlay ni nastavljen.").showAndWait();
            return;
        }

        try {
            paymentContainer.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/example/sn3_nihadajdaroski/payment_form.fxml")
            );

            Parent paymentRoot = loader.load();

            PaymentController pc = loader.getController();
            if (pc != null) {
                pc.setSummary(summary);
                pc.setOnClose(() -> {
                    closePaymentPopup();
                    setStatus("Plačilo zaprto");
                });
                pc.setOnPaymentSuccess(() -> {
                    closePaymentPopup();
                    setStatus("Plačilo uspešno. Ponastavljam obrazec...");
                    Platform.runLater(() -> resetForm(false));
                });
            }

            paymentContainer.getChildren().add(paymentRoot);

            paymentOverlay.setManaged(true);
            paymentOverlay.setVisible(true);
            setStatus("Odprto: Plačilo");

            paymentOverlay.setOnMouseClicked(ev -> {
                if (ev.getTarget() == paymentOverlay) {
                    closePaymentPopup();
                    setStatus("Plačilo zaprto (klik na ozadje)");
                }
            });

        } catch (Exception ex) {
            ex.printStackTrace();
            setStatus("Napaka pri odpiranju plačila");
            new Alert(Alert.AlertType.ERROR,
                    "Ne najdem ali ne morem naložiti payment_form.fxml.\n\n" + ex).showAndWait();
        }
    }

    private void closePaymentPopup() {
        if (paymentOverlay == null || paymentContainer == null) return;

        paymentContainer.getChildren().clear();
        paymentOverlay.setVisible(false);
        paymentOverlay.setManaged(false);
        paymentOverlay.setOnMouseClicked(null);
    }

    /* =========================
       Summary record (DTO)
       ========================= */
    public record ReservationSummary(
            String destination,
            LocalDate from,
            LocalDate to,
            long nights,
            int adults,
            int teens,
            int kids,
            String accommodation,
            String transport,
            String customer,
            BigDecimal total,
            BigDecimal fee,
            BigDecimal discount,
            BigDecimal transportFee,
            List<String> requirements,
            BigDecimal requirementsFee,
            String specialRequestsText
    ) {}

    private void openFromFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Odpri datoteko");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text (*.txt)", "*.txt"));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("All files (*.*)", "*.*"));

        File file = fc.showOpenDialog(responsiveRoot != null ? responsiveRoot.getScene().getWindow() : null);
        if (file == null) {
            setStatus("Odpiranje preklicano");
            return;
        }
        setStatus("Izbrana datoteka: " + file.getName());
    }
}