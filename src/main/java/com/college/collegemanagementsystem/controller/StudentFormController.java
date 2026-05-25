// src/main/java/com/college/collegemanagementsystem/controller/StudentFormController.java
package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.service.ClassService;
import com.college.collegemanagementsystem.service.StudentService;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.embed.swing.SwingFXUtils;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.function.Consumer;

public class StudentFormController {
    @FXML
    private ImageView studentImageView;
    @FXML
    private TextField studentIdField;
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    @FXML
    private DatePicker dobPicker;
    @FXML
    private ComboBox<String> genderCombo;
    @FXML
    private TextField addressField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField emailField;
    @FXML
    private ComboBox<String> classCombo;
    @FXML
    private Button saveButton;
    @FXML
    private Button uploadImageButton;
    @FXML
    private Button captureImageButton;
    @FXML
    private Button cancelButton;

    private StudentService studentService = new StudentService();
    private ClassService classService;
    private Student currentStudent;
    private Consumer<Void> onSaveCallback; // Use Consumer instead of custom interface
    private boolean isViewMode = false;
    private byte[] currentImageData;

    @FXML
    public void initialize() {
        setupGenderCombo();
        loadDefaultImage();
    }

    public void setStudent(Student student) {
        this.currentStudent = student;
        if (student == null) {
            // Add mode
            if (saveButton != null) {
                saveButton.setText("Add Student");
            }
            isViewMode = false;
        } else {
            // Edit/View mode
            loadStudentData();
            // Check view mode safely
            boolean isView = isViewMode();
            if (isView) {
                setViewMode();
                isViewMode = true;
            } else {
                if (saveButton != null) {
                    saveButton.setText("Update Student");
                }
                isViewMode = false;
            }
        }
    }

    public void setClassService(ClassService classService) {
        this.classService = classService;
        loadClasses();
    }

    public void setOnSaveCallback(Consumer<Void> callback) {
        this.onSaveCallback = callback;
    }

    private boolean isViewMode() {
        try {
            // Safely check if we're in view mode
            if (cancelButton != null && cancelButton.getScene() != null) {
                Stage stage = (Stage) cancelButton.getScene().getWindow();
                if (stage != null && stage.getTitle() != null) {
                    return stage.getTitle().contains("View");
                }
            }
        } catch (Exception e) {
            // If we can't determine, assume edit mode
            return false;
        }
        return false;
    }

    private void setupGenderCombo() {
        if (genderCombo != null) {
            genderCombo.getItems().addAll("Male", "Female", "Other");
        }
    }

    private void loadClasses() {
        if (classCombo == null || classService == null) return;

        try {
            classCombo.getItems().clear();
            var classes = classService.getAllClasses();
            for (var clazz : classes) {
                classCombo.getItems().add(clazz.getClassName());
            }
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load classes: " + e.getMessage());
        }
    }

    private void loadStudentData() {
        if (currentStudent != null) {
            if (studentIdField != null) studentIdField.setText(currentStudent.getStudentId());
            if (firstNameField != null) firstNameField.setText(currentStudent.getFirstName());
            if (lastNameField != null) lastNameField.setText(currentStudent.getLastName());
            if (dobPicker != null) dobPicker.setValue(currentStudent.getDateOfBirth());
            if (genderCombo != null) genderCombo.setValue(currentStudent.getGender());
            if (addressField != null) addressField.setText(currentStudent.getAddress());
            if (phoneField != null) phoneField.setText(currentStudent.getPhone());
            if (emailField != null) emailField.setText(currentStudent.getEmail());
            if (classCombo != null) classCombo.setValue(currentStudent.getClassName());

            // Load student image if available
            loadStudentImage();
        }
    }

    private void loadStudentImage() {
        if (studentImageView == null) return;

        if (currentStudent != null && currentStudent.getImagePath() != null &&
                !currentStudent.getImagePath().isEmpty()) {
            try {
                File imageFile = new File(currentStudent.getImagePath());
                if (imageFile.exists()) {
                    Image image = new Image(imageFile.toURI().toString());
                    if (image.getException() == null) {
                        studentImageView.setImage(image);
                        return;
                    }
                }
            } catch (Exception e) {
                // Fall through to default image
            }
        }

        loadDefaultImage();
    }

    private void loadDefaultImage() {
        if (studentImageView == null) return;

        try {
            Image defaultImage = new Image(getClass().getResourceAsStream("/images/default-avatar.png"));
            if (defaultImage.getException() == null) {
                studentImageView.setImage(defaultImage);
            }
        } catch (Exception e) {
            // Fallback handled by CSS
        }
    }

    private void setViewMode() {
        if (studentIdField != null) studentIdField.setEditable(false);
        if (firstNameField != null) firstNameField.setEditable(false);
        if (lastNameField != null) lastNameField.setEditable(false);
        if (dobPicker != null) dobPicker.setEditable(false);
        if (genderCombo != null) genderCombo.setDisable(true);
        if (addressField != null) addressField.setEditable(false);
        if (phoneField != null) phoneField.setEditable(false);
        if (emailField != null) emailField.setEditable(false);
        if (classCombo != null) classCombo.setDisable(true);
        if (saveButton != null) saveButton.setVisible(false);
        if (uploadImageButton != null) uploadImageButton.setVisible(false);
        if (captureImageButton != null) captureImageButton.setVisible(false);
    }

    @FXML
    protected void handleSave(ActionEvent event) {
        if (isViewMode) return;

        try {
            Student student = new Student();
            if (currentStudent != null) {
                student.setId(currentStudent.getId());
                student.setImagePath(currentStudent.getImagePath());
            }

            if (studentIdField != null) student.setStudentId(studentIdField.getText().trim());
            if (firstNameField != null) student.setFirstName(firstNameField.getText().trim());
            if (lastNameField != null) student.setLastName(lastNameField.getText().trim());
            if (dobPicker != null) student.setDateOfBirth(dobPicker.getValue());
            if (genderCombo != null) student.setGender(genderCombo.getValue().toUpperCase());
            if (addressField != null) student.setAddress(addressField.getText().trim());
            if (phoneField != null) student.setPhone(phoneField.getText().trim());
            if (emailField != null) student.setEmail(emailField.getText().trim());
            if (classCombo != null) student.setClassId(getClassIdByName(classCombo.getValue()));

            String successMessage;
            if (currentStudent == null) {
                studentService.createStudent(student, currentImageData);
                successMessage = "Student created successfully!";
            } else {
                studentService.updateStudent(student, currentImageData);
                successMessage = "Student updated successfully!";
            }

            if (onSaveCallback != null) {
                onSaveCallback.accept(null); // Call the callback method
            }

            if (saveButton != null) {
                Stage stage = (Stage) saveButton.getScene().getWindow();
                stage.close();
            }

            AlertUtil.showInfo("Success", successMessage);

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to save student: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUploadImage(ActionEvent event) {
        if (isViewMode || studentImageView == null) return;

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Student Image");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        String userHome = System.getProperty("user.home");
        File picturesDir = new File(userHome + "/Pictures");
        if (picturesDir.exists()) {
            fileChooser.setInitialDirectory(picturesDir);
        }

        if (studentImageView.getScene() != null) {
            File selectedFile = fileChooser.showOpenDialog(studentImageView.getScene().getWindow());
            if (selectedFile != null) {
                loadImageFromFile(selectedFile);
            }
        }
    }

    @FXML
    protected void handleCaptureImage(ActionEvent event) {
        if (isViewMode) return;

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Camera Capture");
        alert.setHeaderText("Windows Camera Integration");
        alert.setContentText(
                "To capture a photo from your webcam:\n\n" +
                        "1. Click 'OK' to open your default camera app\n" +
                        "2. Take a photo and save it to your Pictures folder\n" +
                        "3. Return to this application and click 'Upload Image'\n" +
                        "4. Select the photo you just took"
        );
        alert.showAndWait();

        try {
            if (Desktop.isDesktopSupported()) {
                ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "start microsoft.windows.camera:");
                pb.start();
            }
        } catch (Exception e) {
            // Camera app couldn't be opened, but instructions are shown
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        if (cancelButton != null) {
            Stage stage = (Stage) cancelButton.getScene().getWindow();
            stage.close();
        }
    }

    private void loadImageFromFile(File file) {
        if (studentImageView == null) return;

        try {
            BufferedImage bufferedImage = ImageIO.read(file);
            if (bufferedImage != null) {
                BufferedImage resizedImage = resizeImage(bufferedImage, 200, 200);
                Image fxImage = SwingFXUtils.toFXImage(resizedImage, null);
                studentImageView.setImage(fxImage);

                // Convert to bytes for saving
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(resizedImage, "png", baos);
                currentImageData = baos.toByteArray();
            }
        } catch (IOException e) {
            AlertUtil.showError("Image Error", "Could not load image: " + e.getMessage());
        }
    }

    private BufferedImage resizeImage(BufferedImage originalImage, int targetWidth, int targetHeight) {
        BufferedImage resizedImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resizedImage.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(originalImage, 0, 0, targetWidth, targetHeight, null);
        g.dispose();
        return resizedImage;
    }

    private int getClassIdByName(String className) {
        if (className == null || className.isEmpty() || classService == null) return 0;
        try {
            var classes = classService.getAllClasses();
            for (var clazz : classes) {
                if (className.equals(clazz.getClassName())) {
                    return clazz.getId();
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return 0;
    }
}