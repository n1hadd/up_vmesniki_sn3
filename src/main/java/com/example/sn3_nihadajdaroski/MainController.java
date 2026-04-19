package com.example.sn3_nihadajdaroski;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class MainController {

    @FXML private GridPane gridWide;
    @FXML private ScrollPane scrollNarrow;
    @FXML private StackPane responsiveRoot;

    @FXML private StackPane appStack;
    @FXML private StackPane paymentOverlay;
    @FXML private VBox paymentContainer;

    private boolean isNarrow = false;
    private final PauseTransition debounce = new PauseTransition(Duration.millis(80));

    private static final double NARROW_THRESHOLD = 1140;

    @FXML
    public void initialize() {

        Runnable applyLayout = () -> {
            Scene scene = responsiveRoot.getScene();
            if (scene == null) return;

            boolean narrow = scene.getWidth() < NARROW_THRESHOLD;

            if (narrow == isNarrow) return; // ne preklapljaj po nepotrebnem
            isNarrow = narrow;

            gridWide.setVisible(!narrow);
            gridWide.setManaged(!narrow);

            scrollNarrow.setVisible(narrow);
            scrollNarrow.setManaged(narrow);
        };

        Runnable applyLayoutDebounced = () -> {
            debounce.stop();
            debounce.setOnFinished(e -> applyLayout.run());
            debounce.playFromStart();
        };

        responsiveRoot.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) return;

            newScene.widthProperty().addListener((o, oldW, newW) -> applyLayoutDebounced.run());

            javafx.application.Platform.runLater(applyLayout);
        });
    }
}