package com.nims.controller;

import com.nims.dao.SyncLogDAO;
import com.nims.model.SyncLogEntry;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class SyncLogController {

    @FXML private TableView<SyncLogEntry>            logTable;
    @FXML private TableColumn<SyncLogEntry,String>   colUuid;
    @FXML private TableColumn<SyncLogEntry,String>   colStatus;
    @FXML private TableColumn<SyncLogEntry,String>   colError;
    @FXML private TableColumn<SyncLogEntry,String>   colTime;

    private final SyncLogDAO syncLogDAO = new SyncLogDAO();

    @FXML
    public void initialize() {
        colUuid.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTxnUuid()));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
        colError.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getErrorMsg()));
        colTime.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAttemptedAt()));

        // Colour code the status column
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); }
                else {
                    setText(item);
                    setStyle("SUCCESS".equals(item) ? "-fx-text-fill: green; -fx-font-weight: bold;"
                           : "FAILED".equals(item)  ? "-fx-text-fill: red;   -fx-font-weight: bold;"
                           : "-fx-text-fill: orange;");
                }
            }
        });

        loadLog();
    }

    @FXML
    private void handleRefresh() { loadLog(); }

    private void loadLog() {
        try {
            logTable.setItems(FXCollections.observableArrayList(syncLogDAO.getAll()));
        } catch (Exception e) {
            System.err.println("Could not load sync log: " + e.getMessage());
        }
    }

    @FXML
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/nims/views/dashboard.fxml"));
            Stage stage = (Stage) logTable.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 600));
            stage.setTitle("NIMS - Dashboard");
        } catch (Exception e) {
            System.err.println("Could not go back: " + e.getMessage());
        }
    }
}