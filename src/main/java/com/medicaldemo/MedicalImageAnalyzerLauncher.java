package com.medicaldemo;

import javafx.application.Application;

//Starts the JavaFX application from a regular Java main class for IDE launch support.
public final class MedicalImageAnalyzerLauncher {
    private MedicalImageAnalyzerLauncher() {
    }

    public static void main(String[] args) {
        Application.launch(MedicalImageAnalyzer.class, args);
    }
}
