package com.example.sn3_nihadajdaroski;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.Duration;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class PaymentController {

    @FXML private TextField tfCardNumber;
    @FXML private TextField tfCardHolder;
    @FXML private TextField tfExpiry; // MM/YY
    @FXML private TextField tfCvc;

    @FXML private Button btnBack;
    @FXML private Button btnPay;
    @FXML private Label lblPaymentStatus;

    // optional summary labels
    @FXML private Label lblSummaryDestination;
    @FXML private Label lblSummaryDates;
    @FXML private Label lblSummaryGuests;
    @FXML private Label lblSummaryPrice;

    private MainController.ReservationSummary summary;

    private Runnable onClose = () -> {};
    private Runnable onPaymentSuccess = () -> {};

    private static final String INVALID_CLASS = "invalid";
    private boolean formattingCard = false;
    private boolean formattingExpiry = false;

    @FXML
    public void initialize() {
        if (btnBack != null) btnBack.setOnAction(e -> onClose.run());
        if (btnPay != null) btnPay.setOnAction(e -> pay());

        setupCardNumberFormatter(); // spaces each 4 digits
        setupExpiryFormatter();     // slash after 2 digits
        setupCvcFormatter();        // digits only, max 4

        setInfo("Vnesi podatke za plačilo (demo).");
    }

    public void setSummary(MainController.ReservationSummary summary) {
        this.summary = summary;
        renderSummary();
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose != null ? onClose : () -> {};
    }

    public void setOnPaymentSuccess(Runnable onPaymentSuccess) {
        this.onPaymentSuccess = onPaymentSuccess != null ? onPaymentSuccess : () -> {};
    }

    /* =========================
       UI helpers
       ========================= */
    private void setInfo(String msg) {
        if (lblPaymentStatus != null) lblPaymentStatus.setText(msg);
    }

    private void markInvalid(TextField tf) {
        if (tf == null) return;
        if (!tf.getStyleClass().contains(INVALID_CLASS)) tf.getStyleClass().add(INVALID_CLASS);
    }

    private void clearInvalid(TextField tf) {
        if (tf == null) return;
        tf.getStyleClass().remove(INVALID_CLASS);
    }

    private void clearValidationStyles() {
        clearInvalid(tfCardNumber);
        clearInvalid(tfCardHolder);
        clearInvalid(tfExpiry);
        clearInvalid(tfCvc);
    }

    private void renderSummary() {
        if (summary == null) return;

        if (lblSummaryDestination != null) lblSummaryDestination.setText("Destinacija: " + summary.destination());
        if (lblSummaryDates != null) lblSummaryDates.setText("Datum: " + summary.from() + " – " + summary.to() + " (" + summary.nights() + " noči)");
        if (lblSummaryGuests != null) lblSummaryGuests.setText("Osebe: " + summary.adults() + " / " + summary.teens() + " / " + summary.kids());
        if (lblSummaryPrice != null) lblSummaryPrice.setText("Skupaj: " + summary.total() + " €");
    }

    /* =========================
       Input formatters
       ========================= */
    private void setupCardNumberFormatter() {
        if (tfCardNumber == null) return;

        tfCardNumber.textProperty().addListener((obs, oldText, newText) -> {
            if (formattingCard) return;
            if (newText == null) return;

            String digits = newText.replaceAll("[^0-9]", "");
            if (digits.length() > 19) digits = digits.substring(0, 19);

            String formatted = formatCardDigits(digits);

            if (!formatted.equals(newText)) {
                int caret = tfCardNumber.getCaretPosition();
                int digitsBeforeCaret = countDigits(newText, caret);

                formattingCard = true;
                tfCardNumber.setText(formatted);
                tfCardNumber.positionCaret(caretPositionForDigits(formatted, digitsBeforeCaret));
                formattingCard = false;
            }
        });
    }

    private void setupExpiryFormatter() {
        if (tfExpiry == null) return;

        tfExpiry.textProperty().addListener((obs, oldText, newText) -> {
            if (formattingExpiry) return;
            if (newText == null) return;

            String digits = newText.replaceAll("[^0-9]", "");
            if (digits.length() > 4) digits = digits.substring(0, 4);

            String formatted = (digits.length() <= 2) ? digits : (digits.substring(0, 2) + "/" + digits.substring(2));

            if (!formatted.equals(newText)) {
                formattingExpiry = true;
                tfExpiry.setText(formatted);
                tfExpiry.positionCaret(formatted.length());
                formattingExpiry = false;
            }
        });
    }

    private void setupCvcFormatter() {
        if (tfCvc == null) return;

        tfCvc.textProperty().addListener((obs, oldText, newText) -> {
            if (newText == null) return;

            String digits = newText.replaceAll("[^0-9]", "");
            if (digits.length() > 4) digits = digits.substring(0, 4);

            if (!digits.equals(newText)) {
                int caret = tfCvc.getCaretPosition();
                tfCvc.setText(digits);
                tfCvc.positionCaret(Math.min(digits.length(), caret));
            }
        });
    }

    private String formatCardDigits(String digits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    private int countDigits(String text, int upToIndexExclusive) {
        int n = 0;
        int limit = Math.min(upToIndexExclusive, text.length());
        for (int i = 0; i < limit; i++) if (Character.isDigit(text.charAt(i))) n++;
        return n;
    }

    private int caretPositionForDigits(String formatted, int digitsBeforeCaret) {
        if (digitsBeforeCaret <= 0) return 0;

        int digitsSeen = 0;
        for (int i = 0; i < formatted.length(); i++) {
            if (Character.isDigit(formatted.charAt(i))) digitsSeen++;
            if (digitsSeen == digitsBeforeCaret) return i + 1;
        }
        return formatted.length();
    }

    /* =========================
       Payment logic (demo)
       ========================= */
    private void pay() {
        clearValidationStyles();

        List<String> errors = validatePayment();
        if (!errors.isEmpty()) {
            setInfo("Napaka:\n• " + String.join("\n• ", errors));
            return;
        }

        setInfo("Obdelujem plačilo... (demo)");
        if (btnPay != null) btnPay.setDisable(true);
        if (btnBack != null) btnBack.setDisable(true);

        PauseTransition pt = new PauseTransition(Duration.seconds(1.2));
        pt.setOnFinished(e -> onPaymentSuccess.run());
        pt.playFromStart();
    }

    private List<String> validatePayment() {
        List<String> errors = new ArrayList<>();

        String number = normDigits(tfCardNumber != null ? tfCardNumber.getText() : "");
        String holder = safe(tfCardHolder);
        String expiry = safe(tfExpiry);
        String cvc = safe(tfCvc);

        if (number.isBlank()) {
            errors.add("Vnesi številko kartice.");
            markInvalid(tfCardNumber);
        } else if (number.length() != 16) {
            errors.add("Demo: kartica mora imeti natanko 16 številk (npr. 4242 4242 4242 4242).");
            markInvalid(tfCardNumber);
        } else if (!(number.startsWith("4") || number.startsWith("5"))) {
            errors.add("Demo: kartica se mora začeti z 4 (Visa) ali 5 (MasterCard).");
            markInvalid(tfCardNumber);
        }

        if (holder.isBlank()) { errors.add("Vnesi ime na kartici."); markInvalid(tfCardHolder); }

        if (expiry.isBlank()) { errors.add("Vnesi veljavnost (MM/YY)."); markInvalid(tfExpiry); }
        else if (!expiry.matches("^(0[1-9]|1[0-2])\\/\\d{2}$")) { errors.add("Veljavnost mora biti MM/YY (npr. 03/28)."); markInvalid(tfExpiry); }
        else {
            YearMonth ym = parseExpiry(expiry);
            if (ym == null) { errors.add("Veljavnost ni veljavna."); markInvalid(tfExpiry); }
            else if (ym.isBefore(YearMonth.now())) { errors.add("Kartica je potekla."); markInvalid(tfExpiry); }
        }

        if (cvc.isBlank()) { errors.add("Vnesi CVC."); markInvalid(tfCvc); }
        else if (!cvc.matches("^\\d{3,4}$")) { errors.add("CVC mora imeti 3 ali 4 številke."); markInvalid(tfCvc); }

        return errors;
    }

    private YearMonth parseExpiry(String mmYY) {
        try {
            int mm = Integer.parseInt(mmYY.substring(0, 2));
            int yy = Integer.parseInt(mmYY.substring(3, 5));
            return YearMonth.of(2000 + yy, mm);
        } catch (Exception e) {
            return null;
        }
    }

    private String safe(TextField tf) {
        return tf == null || tf.getText() == null ? "" : tf.getText().trim();
    }

    private String normDigits(String s) {
        return s == null ? "" : s.replaceAll("[^0-9]", "");
    }

    private boolean luhnValid(String digits) {
        int sum = 0;
        boolean alt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int n = digits.charAt(i) - '0';
            if (alt) { n *= 2; if (n > 9) n -= 9; }
            sum += n;
            alt = !alt;
        }
        return sum % 10 == 0;
    }
}