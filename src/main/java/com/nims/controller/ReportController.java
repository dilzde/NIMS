package com.nims.controller;

import com.nims.dao.ReportDAO.ReportRow;
import com.nims.service.ReportService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.time.LocalDate;
import java.util.List;

public class ReportController {

    @FXML private DatePicker dpFrom, dpTo;
    @FXML private Label      summaryLabel;
    @FXML private Label      statusLabel;

    @FXML private TableView<ReportRow>            reportTable;
    @FXML private TableColumn<ReportRow,String>   colProduct;
    @FXML private TableColumn<ReportRow,String>   colSku;
    @FXML private TableColumn<ReportRow,String>   colType;
    @FXML private TableColumn<ReportRow,Integer>  colQty;
    @FXML private TableColumn<ReportRow,String>   colUser;
    @FXML private TableColumn<ReportRow,String>   colTimestamp;
    @FXML private TableColumn<ReportRow,String>   colSync;

    private final ReportService reportService = new ReportService();
    private List<ReportRow> currentRows;

    @FXML
    public void initialize() {
        // Set default date range to last 7 days
        dpFrom.setValue(LocalDate.now().minusDays(7));
        dpTo.setValue(LocalDate.now());

        colProduct.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().productName));
        colSku.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().sku));
        colType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().txnType));
        colQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().quantity).asObject());
        colUser.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().performedBy));
        colTimestamp.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().timestamp));
        colSync.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().syncStatus));
    }

    @FXML
    private void handleGenerate() {
        if (dpFrom.getValue() == null || dpTo.getValue() == null) {
            showStatus("Please select both a From and To date.", "red");
            return;
        }
        try {
            currentRows = reportService.getReport(dpFrom.getValue(), dpTo.getValue());
            reportTable.setItems(FXCollections.observableArrayList(currentRows));

            int totalIn  = currentRows.stream().filter(r -> r.txnType.equals("RECEIVE")).mapToInt(r -> r.quantity).sum();
            int totalOut = currentRows.stream().filter(r -> r.txnType.equals("DEDUCT")).mapToInt(r -> r.quantity).sum();
            summaryLabel.setText("Transactions: " + currentRows.size()
                + "  |  Units In: " + totalIn
                + "  |  Units Out: " + totalOut);
            showStatus("", "black");
        } catch (Exception e) {
            showStatus("Error: " + e.getMessage(), "red");
        }
    }

    @FXML
    private void handleExport() {
        if (currentRows == null || currentRows.isEmpty()) {
            showStatus("Generate a report first before exporting.", "red");
            return;
        }
        try {
            String path = reportService.exportToCsv(currentRows);
            showStatus("Exported to: " + path, "green");
        } catch (Exception e) {
            showStatus("Export failed: " + e.getMessage(), "red");
        }
    }

    @FXML
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/nims/views/dashboard.fxml"));
            Stage stage = (Stage) dpFrom.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 600));
            stage.setTitle("NIMS - Dashboard");
        } catch (Exception e) { showStatus(e.getMessage(), "red"); }
    }

    private void showStatus(String msg, String colour) {
        statusLabel.setText(msg);
        statusLabel.setStyle("-fx-text-fill: " + colour + ";");
    }
}