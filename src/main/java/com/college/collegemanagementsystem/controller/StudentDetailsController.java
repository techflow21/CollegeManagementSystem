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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import javax.imageio.ImageIO;

import java.awt.*;

import java.awt.TextField;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

public class StudentDetailsController {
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
    private Button updateStudentButton;
    @FXML
    private Button uploadImageButton;
    @FXML
    private Button captureImageButton;
    @FXML
    private Button backButton;

    private StudentService studentService = new StudentService();
    private ClassService classService = new ClassService();
    private Student currentStudent;
    private byte[] studentImageBytes; // Store image bytes for saving

    @FXML
    public void initialize() {
        setupGenderCombo();
        loadClasses();

        // Test if desktop operations are supported
        if (!Desktop.isDesktopSupported()) {
            captureImageButton.setDisable(true);
            captureImageButton.setText("Camera Not Supported");
        }
    }

    public void setStudent(Student student) {
        this.currentStudent = student;
        loadStudentData();
    }

    private void setupGenderCombo() {
        genderCombo.getItems().addAll("Male", "Female", "Other");
    }

    private void loadClasses() {
        try {
            var classes = classService.getAllClasses();
            classCombo.getItems().clear();
            for (var clazz : classes) {
                classCombo.getItems().add(clazz.getClassName());
            }
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load classes: " + e.getMessage());
        }
    }

    private void loadStudentData() {
        if (currentStudent != null) {
            studentIdField.setText(currentStudent.getStudentId());
            firstNameField.setText(currentStudent.getFirstName());
            lastNameField.setText(currentStudent.getLastName());
            dobPicker.setValue(currentStudent.getDateOfBirth());
            genderCombo.setValue(currentStudent.getGender());
            addressField.setText(currentStudent.getAddress());
            phoneField.setText(currentStudent.getPhone());
            emailField.setText(currentStudent.getEmail());
            classCombo.setValue(currentStudent.getClassName());

            loadStudentImage();
        }
    }

    private void loadStudentImage() {
        // Show default avatar or existing student image
        try {
            if (currentStudent != null && currentStudent.getImagePath() != null &&
                    !currentStudent.getImagePath().isEmpty()) {
                File imageFile = new File(currentStudent.getImagePath());
                if (imageFile.exists()) {
                    Image image = new Image(imageFile.toURI().toString());
                    studentImageView.setImage(image);
                    return;
                }
            }
            // Load default avatar
            Image defaultImage = new Image(getClass().getResourceAsStream("/images/default-avatar.png"));
            studentImageView.setImage(defaultImage);
        } catch (Exception e) {
            // Fallback handled by CSS
        }
    }

    @FXML
    protected void handleUpdateStudent(ActionEvent event) {
        try {
            Student student = new Student();
            student.setId(currentStudent.getId());
            student.setStudentId(studentIdField.getText().trim());
            student.setFirstName(firstNameField.getText().trim());
            student.setLastName(lastNameField.getText().trim());
            student.setDateOfBirth(dobPicker.getValue());
            student.setGender(genderCombo.getValue());
            student.setAddress(addressField.getText().trim());
            student.setPhone(phoneField.getText().trim());
            student.setEmail(emailField.getText().trim());
            student.setClassId(getClassIdByName(classCombo.getValue()));
            student.setImagePath(currentStudent.getImagePath()); // Keep existing image path

            // Pass both student and image bytes to updateStudent
            studentService.updateStudent(student, studentImageBytes);

            Stage stage = (Stage) backButton.getScene().getWindow();
            stage.close();

            AlertUtil.showInfo("Success", "Student updated successfully!");

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update student: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUploadImage(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Student Image");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );

        // Set initial directory to user's pictures folder
        String userHome = System.getProperty("user.home");
        fileChooser.setInitialDirectory(new java.io.File(userHome + "/Pictures"));

        File selectedFile = fileChooser.showOpenDialog(studentImageView.getScene().getWindow());
        if (selectedFile != null) {
            loadImageFromFile(selectedFile);
        }
    }

    @FXML
    protected void handleCaptureImage(ActionEvent event) {
        // For Windows + Java 21, use this simple approach:
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Camera Capture");
        alert.setHeaderText("Windows Camera Integration");
        alert.setContentText(
                "To capture a photo from your webcam:\n\n" +
                        "1. Click 'OK' to open your default camera app\n" +
                        "2. Take a photo and save it to your Pictures folder\n" +
                        "3. Return to this application and click 'Upload Image'\n" +
                        "4. Select the photo you just took\n\n" +
                        "This is the most reliable method for Windows systems."
        );
        alert.showAndWait();

        // Try to open Windows Camera app
        try {
            if (Desktop.isDesktopSupported()) {
                ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "start microsoft.windows.camera:");
                pb.start();
            }
        } catch (Exception e) {
            // Camera app couldn't be opened, but instructions are already shown
        }
    }

    @FXML
    protected void handleBack(ActionEvent event) {
        Stage stage = (Stage) backButton.getScene().getWindow();
        stage.close();
    }

    private void loadImageFromFile(File file) {
        try {
            BufferedImage bufferedImage = ImageIO.read(file);
            if (bufferedImage != null) {
                // Resize image to 200x200
                BufferedImage resizedImage = resizeImage(bufferedImage, 200, 200);
                Image fxImage = SwingFXUtils.toFXImage(resizedImage, null);
                studentImageView.setImage(fxImage);

                // Convert to bytes for storage
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(resizedImage, "png", baos);
                studentImageBytes = baos.toByteArray();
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
        if (className == null || className.isEmpty()) return 0;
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