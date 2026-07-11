package com.nims.controller;

import com.nims.model.Branch;
import com.nims.model.Product;
import com.nims.service.ProductService;
import com.nims.service.TransferService;
import com.nims.util.ConfigLoader;
import com.nims.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.List;
import java.util.stream.Collectors;

public class TransferController {

    @FXML private TextField          searchField;
    @FXML private TextField          scanField;
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product,String>  colName;
    @FXML private TableColumn<Product,String>  colSku;
    @FXML private TableColumn<Product,Integer> colQty;
    @FXML private Spinner<Integer>   quantitySpinner;
    @FXML private ChoiceBox<Branch>  destinationBox;
    @FXML private TextArea           notesArea;
    @FXML private Label              resultLabel;

    private final ProductService productService = new ProductService();
    private final TransferService transferService = new TransferService();

    @FXML
    public void initialize() {
        colName.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getName()));
        colSku.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getSku()));
        colQty.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getCurrentQuantity()));

        quantitySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 9999, 1));

        // Populate destination box, exclude current branch
        int currentBranchId = ConfigLoader.getBranchId();
        List<Branch> allBranches = transferService.getAllBranches();
        List<Branch> otherBranches = allBranches.stream()
            .filter(b -> b.getBranchId() != currentBranchId)
            .collect(Collectors.toList());
        destinationBox.setItems(FXCollections.observableArrayList(otherBranches));
        if (!otherBranches.isEmpty()) {
            destinationBox.setValue(otherBranches.get(0));
        }

        loadProducts(productService.getAllWithStock());

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.isBlank()) loadProducts(productService.getAllWithStock());
            else                  loadProducts(productService.search(newVal));
        });

        // Barcode scanning
        scanField.setOnAction(event -> {
            String scanVal = scanField.getText();
            if (scanVal == null || scanVal.isBlank()) return;

            Product p = productService.findByBarcode(scanVal);
            if (p != null) {
                // select in table
                for (Product item : productTable.getItems()) {
                    if (item.getProductId() == p.getProductId()) {
                        productTable.getSelectionModel().select(item);
                        break;
                    }
                }
                quantitySpinner.requestFocus();
                showResult("Barcode scanned: " + p.getName(), "green");
            } else {
                showResult("Barcode not found.", "red");
            }
            scanField.clear();
        });
    }

    private void loadProducts(List<Product> products) {
        productTable.setItems(FXCollections.observableArrayList(products));
    }

    @FXML
    private void handleConfirm() {
        resultLabel.setText("");

        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showResult("Please select a product.", "red");
            return;
        }

        Branch destination = destinationBox.getValue();
        if (destination == null) {
            showResult("Please select a destination branch.", "red");
            return;
        }

        int qty = quantitySpinner.getValue();
        String notes = notesArea.getText();
        int userId = SessionManager.getCurrentUser().getUserId();

        try {
            transferService.createTransfer(selected.getProductId(), qty, destination.getBranchId(), notes, userId);
            showResult("Transfer of " + qty + " " + selected.getUnit() + " to " + destination.getBranchName() + " recorded. Stock deducted here.", "green");
            loadProducts(productService.getAllWithStock());
            quantitySpinner.getValueFactory().setValue(1);
            notesArea.clear();
        } catch (Exception e) {
            showResult(e.getMessage(), "red");
        }
    }

    @FXML
    private void handleCancel() { goBack(); }

    @FXML
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/nims/views/dashboard.fxml"));
            Stage stage = (Stage) searchField.getScene().getWindow();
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
