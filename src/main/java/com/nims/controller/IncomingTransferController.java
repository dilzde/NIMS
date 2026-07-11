package com.nims.controller;

import com.nims.model.Transfer;
import com.nims.service.TransferService;
import com.nims.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.List;

public class IncomingTransferController {

    @FXML private TableView<Transfer> transferTable;
    @FXML private TableColumn<Transfer,String>  colTransferId;
    @FXML private TableColumn<Transfer,Integer> colProduct;
    @FXML private TableColumn<Transfer,Integer> colQty;
    @FXML private TableColumn<Transfer,Integer> colFrom;
    @FXML private TableColumn<Transfer,String>  colDate;
    @FXML private Label resultLabel;

    private final TransferService transferService = new TransferService();

    @FXML
    public void initialize() {
        colTransferId.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getTransferUuid()));
        colProduct.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getProductId()));
        colQty.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getQuantity()));
        colFrom.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getFromBranchId()));
        colDate.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getCreatedAt()));

        loadTransfers();
    }

    private void loadTransfers() {
        List<Transfer> incoming = transferService.getIncomingPending();
        if (incoming.isEmpty()) {
            transferTable.setPlaceholder(new Label("No incoming transfers waiting."));
        }
        transferTable.setItems(FXCollections.observableArrayList(incoming));
    }

    @FXML
    private void handleConfirm() {
        resultLabel.setText("");

        Transfer selected = transferTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showResult("Please select an incoming transfer to confirm.", "red");
            return;
        }

        int userId = SessionManager.getCurrentUser().getUserId();

        try {
            transferService.confirmReceipt(selected.getTransferId(), selected.getProductId(), selected.getQuantity(), userId);
            showResult("Receipt confirmed.", "green");
            loadTransfers();
        } catch (Exception e) {
            showResult(e.getMessage(), "red");
        }
    }

    @FXML
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/nims/views/dashboard.fxml"));
            Stage stage = (Stage) transferTable.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 600));
            stage.setTitle("NIMS - Dashboard");
        } catch (Exception e) {
            showResult("Could not go back: " + e.getMessage(), "red");
        }
    }

    private void showResult(String msg, String colour) {
        resultLabel.setText(msg);
        resultLabel.setStyle("-fx-text-fill: " + colour + ";");
    }
}
