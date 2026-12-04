package com.medicaldemo;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.Locale;

//Provides a desktop interface for loading images and locating pixels above the configured intensity threshold.
public class MedicalImageAnalyzer extends Application {
    //Pixels with an 8-bit grayscale intensity greater than this value are reported as high intensity.
    private static final int INTENSITY_THRESHOLD = 170;

    //The preview, results area, and image description are fields so upload and sample actions can update them.
    private final ImageView imageView = new ImageView();
    private final TextArea results = new TextArea();
    private final Label imageDescription = new Label("Choose an image to preview it here.");

    @Override
    public void start(Stage stage) {
        //The upload action opens a native file chooser, while the sample action runs the supplied 4-by-4 matrix.
        Button uploadButton = new Button("Upload image");
        uploadButton.setOnAction(event -> chooseImage(stage));

        Button sampleButton = new Button("Run sample matrix");
        sampleButton.setOnAction(event -> analyzeSample());

        //Place both image-analysis actions together and add consistent padding around the controls.
        HBox actions = new HBox(10, uploadButton, sampleButton);
        actions.setPadding(new Insets(12));

        //Fit large images inside the preview area without changing their original aspect ratio.
        imageView.setPreserveRatio(true);
        imageView.setFitWidth(560);
        imageView.setFitHeight(520);

        //Keep the image name and dimensions visible above the preview.
        VBox preview = new VBox(8, imageDescription, imageView);
        preview.setPadding(new Insets(12));
        preview.setMinWidth(300);

        //Display analysis output as read-only text and let it expand with the window.
        results.setEditable(false);
        results.setWrapText(false);
        results.setText("Pixels with intensity greater than " + INTENSITY_THRESHOLD
                + " will be listed here.");
        VBox report = new VBox(8, new Label("High intensity pixels"), results);
        report.setPadding(new Insets(12));
        HBox.setHgrow(report, Priority.ALWAYS);
        VBox.setVgrow(results, Priority.ALWAYS);

        HBox content = new HBox(preview, report);
        HBox.setHgrow(preview, Priority.ALWAYS);
        VBox.setVgrow(imageView, Priority.ALWAYS);

        //Assemble the action bar and two-column content, then show the application window.
        BorderPane root = new BorderPane(content);
        root.setTop(actions);
        stage.setTitle("Medical Image Intensity Analyzer");
        stage.setScene(new Scene(root, 1000, 650));
        stage.show();
    }

    private void chooseImage(Stage stage) {
        //Restrict selection to common image types that JavaFX can decode.
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select a medical image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image files", "*.png", "*.jpg", "*.jpeg", "*.bmp", "*.gif"));
        File file = chooser.showOpenDialog(stage);
        //Closing the chooser is a normal cancellation and should leave the current screen unchanged.
        if (file == null) {
            return;
        }

        //Load the selected file synchronously so decoding errors can be checked before changing the preview.
        Image image = new Image(file.toURI().toString(), false);
        if (image.isError()) {
            showError("Could not load image", image.getException() == null
                    ? "The selected file could not be decoded."
                    : image.getException().getMessage());
            return;
        }

        //PixelReader provides the raw ARGB values needed to calculate grayscale intensity.
        PixelReader pixelReader = image.getPixelReader();
        if (pixelReader == null) {
            showError("Unsupported image", "The selected image does not provide readable pixels.");
            return;
        }

        //Update the preview and metadata only after the image has loaded and its pixels are accessible.
        imageView.setImage(image);
        imageDescription.setText(file.getName() + " (" + (int) image.getWidth() + " x "
                + (int) image.getHeight() + ")");
        results.setText(analyzeImage(pixelReader, (int) image.getWidth(), (int) image.getHeight()));
    }

    private void analyzeSample() {
        //Clear the uploaded-image preview and identify the content currently being analyzed.
        imageView.setImage(null);
        imageDescription.setText("Built-in sample matrix (4 x 4)");

        StringBuilder report = new StringBuilder();
        //Start of the original snippet.
        //Plain text pixel values sent to array
        int[][] medicalImage = {
                {120, 125, 130, 140},
                {118, 122, 135, 145},
                {110, 115, 180, 190},
                {105, 112, 185, 200}
        };

        for (int row = 0; row < medicalImage.length; row++) {
            for (int col = 0; col < medicalImage[row].length; col++) {
                int pixel = medicalImage[row][col];
                if (pixel > INTENSITY_THRESHOLD) {
                    report.append("High intensity pixel detected: ")
                            .append(pixel)
                            .append(System.lineSeparator());
                }
            }
        }
        //End of the original snippet.
        results.setText(report.toString());
    }

    private String analyzeImage(PixelReader pixelReader, int width, int height) {
        //Accumulate the result text and count matches while visiting every pixel exactly once.
        StringBuilder report = new StringBuilder();
        int highIntensityCount = 0;

        //Use row-first traversal to report coordinates in the same row/column order as the sample matrix.
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                //JavaFX supplies ARGB pixels; isolate red, green, and blue while ignoring the alpha channel.
                int argb = pixelReader.getArgb(col, row);
                int red = (argb >> 16) & 0xFF;
                int green = (argb >> 8) & 0xFF;
                int blue = argb & 0xFF;
                //Convert color to 8-bit grayscale luminance using the standard perceptual channel weights.
                int intensity = (int) Math.round(0.299 * red + 0.587 * green + 0.114 * blue);

                //Only values strictly greater than the threshold are included in the report.
                if (intensity > INTENSITY_THRESHOLD) {
                    report.append(String.format(Locale.ROOT,
                            "High intensity pixel detected at (row %d, col %d): %d%n",
                            row, col, intensity));
                    highIntensityCount++;
                }
            }
        }

        //Summarize the number of matches and clarify how color pixels were converted for this scan.
        report.append(String.format(Locale.ROOT, "%n%d high intensity pixel(s) found.%n",
                highIntensityCount));
        report.append("Color images are analyzed using grayscale luminance.");
        return report.toString();
    }

    private void showError(String title, String message) {
        //Present image-loading and pixel-access failures to the user instead of silently ignoring them.
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        //Some image decoding exceptions have no message, so provide a readable fallback in that case.
        alert.setContentText(message == null || message.isBlank() ? "No additional details are available." : message);
        alert.showAndWait();
    }

}
