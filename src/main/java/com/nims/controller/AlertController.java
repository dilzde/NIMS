package com.nims.controller;

import com.nims.dao.PurchaseOrderDAO;
import com.nims.model.Product;
import com.nims.service.ProductService;
import com.nims.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class AlertController {

    @FXML private TableView<Product>           alertTable;
    @FXML private TableColumn<Product,String>  colName;
    @FXML private TableColumn<Product,String>  colSku;
    @FXML private TableColumn<Product,Integer> colCurrentQty;
    @FXML private TableColumn<Product,Integer> colThreshold;
    @FXML private TableColumn<Product,Integer> colReorderQty;
    @FXML private Label statusLabel;

    private final ProductService productService = new ProductService();
    private final PurchaseOrderDAO orderDAO = new PurchaseOrderDAO();

    @FXML
    public void initialize() {
        colName.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getName()));
        colSku.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getSku()));
        colCurrentQty.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getCurrentQuantity()));
        colThreshold.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getMinThreshold()));
        colReorderQty.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getReorderQty()));

        alertTable.setItems(FXCollections.observableArrayList(productService.getLowStockProducts()));
    }

    @FXML
    private void handleGenerateOrder() {
        Product selected = alertTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Please select a product first.", "red");
            return;
        }
        try {
            orderDAO.insert(selected.getProductId(), selected.getReorderQty(),
                            SessionManager.getCurrentUser().getUserId());
            showStatus("Draft order created for " + selected.getName(), "green");
        } catch (Exception e) {
            showStatus("Error: " + e.getMessage(), "red");
        }
    }

    @FXML
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/nims/views/dashboard.fxml"));
            Stage stage = (Stage) alertTable.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 600));
            stage.setTitle("NIMS - Dashboard");
        } catch (Exception e) { showStatus(e.getMessage(), "red"); }
    }

    private void showStatus(String msg, String colour) {
        statusLabel.setText(msg);
        statusLabel.setStyle("-fx-text-fill: " + colour + ";");
    }
}