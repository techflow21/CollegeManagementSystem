package com.college.collegemanagementsystem.util;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URL;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;

public class AlertUtil {
    private static final Logger logger = LogManager.getLogger(AlertUtil.class);
    private static final Duration AUTO_DISMISS_DURATION = Duration.seconds(4.5);
    private static final double NOTIFICATION_MARGIN = 18;
    private static final double MIN_NOTIFICATION_WIDTH = 260;
    private static final double MAX_NOTIFICATION_WIDTH = 420;
    private static final Map<Window, NotificationPopup> NOTIFICATION_POPUPS = new WeakHashMap<>();
    private static final String NOTIFICATION_STYLESHEET = loadNotificationStylesheet();

    /**
     * Shows an error alert with the given title and message
     * @param title The alert title
     * @param message The error message
     */
    public static void showError(String title, String message) {
        logger.warn("Showing error alert: {} - {}", title, message);
        showNotification(title, message, NotificationType.ERROR);
    }

    /**
     * Shows an error alert with exception details
     * @param title The alert title
     * @param message The error message
     * @param exception The exception to display details for
     */
    public static void showError(String title, String message, Exception exception) {
        logger.error("Showing error alert with exception: {} - {}", title, message, exception);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(message);
        alert.setContentText("An unexpected error occurred.");

        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        exception.printStackTrace(pw);
        String exceptionText = sw.toString();

        TextArea textArea = new TextArea(exceptionText);
        textArea.setEditable(false);
        textArea.setWrapText(true);

        textArea.setMaxWidth(Double.MAX_VALUE);
        textArea.setMaxHeight(Double.MAX_VALUE);
        GridPane.setVgrow(textArea, Priority.ALWAYS);
        GridPane.setHgrow(textArea, Priority.ALWAYS);

        GridPane expContent = new GridPane();
        expContent.setMaxWidth(Double.MAX_VALUE);
        expContent.add(textArea, 0, 0);

        alert.getDialogPane().setExpandableContent(expContent);
        alert.showAndWait();
    }

    /**
     * Shows an information alert
     * @param title The alert title
     * @param message The information message
     */
    public static void showInfo(String title, String message) {
        logger.info("Showing info alert: {} - {}", title, message);
        showNotification(title, message, NotificationType.SUCCESS);
    }

    /**
     * Shows a confirmation dialog
     * @param title The dialog title
     * @param message The confirmation message
     * @return true if user clicks OK, false otherwise
     */
    public static boolean showConfirmation(String title, String message) {
        logger.info("Showing confirmation dialog: {} - {}", title, message);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    /**
     * Shows a warning alert
     * @param title The alert title
     * @param message The warning message
     */
    public static void showWarning(String title, String message) {
        logger.warn("Showing warning alert: {} - {}", title, message);
        showNotification(title, message, NotificationType.WARNING);
    }

    private static void showNotification(String title, String message, NotificationType type) {
        Runnable notifier = () -> {
            Window targetWindow = resolveTargetWindow();
            if (targetWindow == null) {
                showFallbackAlert(title, message, type);
                return;
            }

            NotificationPopup popup = NOTIFICATION_POPUPS.computeIfAbsent(targetWindow, NotificationPopup::new);
            popup.show(title, message, type);
        };

        if (Platform.isFxApplicationThread()) {
            notifier.run();
        } else {
            Platform.runLater(notifier);
        }
    }

    private static void showFallbackAlert(String title, String message, NotificationType type) {
        Alert.AlertType alertType = switch (type) {
            case SUCCESS -> Alert.AlertType.INFORMATION;
            case ERROR -> Alert.AlertType.ERROR;
            case WARNING -> Alert.AlertType.WARNING;
        };

        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }

    private static Window resolveTargetWindow() {
        return Window.getWindows().stream()
                .filter(Window::isShowing)
                .sorted(Comparator.comparing(Window::isFocused).reversed())
                .findFirst()
                .orElse(null);
    }

    private static String loadNotificationStylesheet() {
        URL stylesheetUrl = AlertUtil.class.getResource("/styles/style.css");
        return stylesheetUrl == null ? null : stylesheetUrl.toExternalForm();
    }

    private enum NotificationType {
        SUCCESS("notification-success", "✓"),
        ERROR("notification-error", "⚠"),
        WARNING("notification-warning", "!");

        private final String styleClass;
        private final String icon;

        NotificationType(String styleClass, String icon) {
            this.styleClass = styleClass;
            this.icon = icon;
        }
    }

    private static final class NotificationPopup {
        private final Window owner;
        private final Popup popup;
        private final VBox container;

        private NotificationPopup(Window owner) {
            this.owner = owner;
            this.popup = new Popup();
            this.container = new VBox(12);
            this.container.setPadding(new Insets(0));
            this.container.setFillWidth(true);
            this.container.getStyleClass().add("notification-overlay");

            if (NOTIFICATION_STYLESHEET != null) {
                this.container.getStylesheets().add(NOTIFICATION_STYLESHEET);
            }

            this.popup.setAutoFix(true);
            this.popup.setAutoHide(false);
            this.popup.setHideOnEscape(false);
            this.popup.getContent().add(container);

            ChangeListener<Number> repositionListener = (observable, oldValue, newValue) -> positionPopup();
            owner.xProperty().addListener(repositionListener);
            owner.yProperty().addListener(repositionListener);
            owner.widthProperty().addListener(repositionListener);
            owner.heightProperty().addListener(repositionListener);

            owner.showingProperty().addListener((observable, oldValue, newValue) -> {
                if (!newValue) {
                    popup.hide();
                    NOTIFICATION_POPUPS.remove(owner);
                }
            });
        }

        private void show(String title, String message, NotificationType type) {
            StackPane notificationCard = createNotificationCard(title, message, type);
            container.getChildren().add(0, notificationCard);

            if (!popup.isShowing()) {
                popup.show(owner);
            }

            positionPopup();
            playShowAnimation(notificationCard);
        }

        private StackPane createNotificationCard(String title, String message, NotificationType type) {
            Label iconLabel = new Label(type.icon);
            iconLabel.getStyleClass().add("notification-icon");

            Label titleLabel = new Label(title);
            titleLabel.getStyleClass().add("notification-title");
            titleLabel.setWrapText(true);

            Label messageLabel = new Label(message);
            messageLabel.getStyleClass().add("notification-message");
            messageLabel.setWrapText(true);
            messageLabel.setMaxWidth(MAX_NOTIFICATION_WIDTH - 120);

            VBox textContainer = new VBox(4, titleLabel, messageLabel);
            textContainer.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(textContainer, Priority.ALWAYS);

            Button closeButton = new Button("✕");
            closeButton.getStyleClass().add("notification-close");
            closeButton.setFocusTraversable(false);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            HBox content = new HBox(12, iconLabel, textContainer, spacer, closeButton);
            content.setAlignment(Pos.TOP_LEFT);

            StackPane card = new StackPane(content);
            card.getStyleClass().addAll("notification-card", type.styleClass);
            card.setMaxWidth(Double.MAX_VALUE);
            card.setOpacity(0);
            card.setTranslateY(-10);

            PauseTransition autoDismiss = new PauseTransition(AUTO_DISMISS_DURATION);
            autoDismiss.setOnFinished(event -> dismiss(card));

            closeButton.setOnAction(event -> {
                autoDismiss.stop();
                dismiss(card);
            });

            card.setOnMouseEntered(event -> autoDismiss.pause());
            card.setOnMouseExited(event -> autoDismiss.play());

            autoDismiss.play();
            return card;
        }

        private void dismiss(StackPane card) {
            if (Boolean.TRUE.equals(card.getProperties().get("closing"))) {
                return;
            }

            card.getProperties().put("closing", true);

            FadeTransition fadeTransition = new FadeTransition(Duration.millis(180), card);
            fadeTransition.setFromValue(card.getOpacity());
            fadeTransition.setToValue(0);

            TranslateTransition translateTransition = new TranslateTransition(Duration.millis(180), card);
            translateTransition.setFromY(card.getTranslateY());
            translateTransition.setToY(-12);

            ParallelTransition transition = new ParallelTransition(fadeTransition, translateTransition);
            transition.setOnFinished(event -> {
                container.getChildren().remove(card);
                if (container.getChildren().isEmpty()) {
                    popup.hide();
                } else {
                    positionPopup();
                }
            });
            transition.play();
        }

        private void playShowAnimation(StackPane card) {
            FadeTransition fadeTransition = new FadeTransition(Duration.millis(220), card);
            fadeTransition.setFromValue(0);
            fadeTransition.setToValue(1);

            TranslateTransition translateTransition = new TranslateTransition(Duration.millis(220), card);
            translateTransition.setFromY(-10);
            translateTransition.setToY(0);

            fadeTransition.play();
            translateTransition.play();
        }

        private void positionPopup() {
            if (!owner.isShowing()) {
                return;
            }

            double availableWidth = Math.max(owner.getWidth() - (NOTIFICATION_MARGIN * 2), MIN_NOTIFICATION_WIDTH);
            double preferredWidth = Math.min(MAX_NOTIFICATION_WIDTH, availableWidth);

            container.setPrefWidth(preferredWidth);
            container.setMaxWidth(preferredWidth);
            container.applyCss();
            container.layout();

            double popupWidth = Math.max(container.prefWidth(-1), MIN_NOTIFICATION_WIDTH);
            double x = owner.getX() + Math.max(NOTIFICATION_MARGIN, owner.getWidth() - popupWidth - NOTIFICATION_MARGIN);
            double y = owner.getY() + NOTIFICATION_MARGIN;

            popup.setX(x);
            popup.setY(y);
        }
    }
}
