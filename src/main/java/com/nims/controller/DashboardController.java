package com.nims.controller;

import com.nims.model.Product;
import com.nims.service.ProductService;
import com.nims.sync.SyncEngine;
import com.nims.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.util.List;

/**
 * DashboardController - the main screen after login.
 *
 * Shows a stock overview table, a low-stock alert panel,
 * and a sync status label. The sync engine updates the status
 * label from its background thread.
 */
public class DashboardController {

    // Stock overview table columns
    @FXML private TableView<Product>         stockTable;
    @FXML private TableColumn<Product,String> colName;
    @FXML private TableColumn<Product,String> colSku;
    @FXML private TableColumn<Product,String> colCategory;
    @FXML private TableColumn<Product,Integer> colQty;
    @FXML private TableColumn<Product,String> colStatus;

    // Low-stock alert panel
    @FXML private VBox    alertPanel;
    @FXML private ListView<String> alertList;

    // Sync indicator label (updated by SyncEngine)
    @FXML public  Label syncStatusLabel;

    // Welcome label showing logged-in user's name
    @FXML private Label welcomeLabel;

    @FXML private Label incomingBadge;

    private final ProductService productService = new ProductService();
    private final com.nims.service.TransferService transferService = new com.nims.service.TransferService();
    private final SyncEngine syncEngine = new SyncEngine();

    /** Called automatically by JavaFX when the screen loads */
    @FXML
    public void initialize() {
        // Show welcome message
        welcomeLabel.setText("Welcome, " + SessionManager.getCurrentUser().getFullName());

        // Hide manager-only menu items if user is STAFF
        // (handled in FXML with fx:id checks)

        // Wire table columns to Product fields
        colName.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getName()));
        colSku.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getSku()));
        colCategory.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getCategory()));
        colQty.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getCurrentQuantity()));
        colStatus.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getStatus()));

        // Colour the Status column: LOW = red, OK = green
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); }
                else {
                    setText(item);
                    setStyle("LOW".equals(item)
                        ? "-fx-text-fill: red; -fx-font-weight: bold;"
                        : "-fx-text-fill: green;");
                }
            }
        });

        // Load and display products
        refreshStock();

        // Start the background sync engine
        syncEngine.start(syncStatusLabel);
    }

    /** Reload the stock table and alert panel */
    public void refreshStock() {
        List<Product> products = productService.getAllWithStock();
        stockTable.setItems(FXCollections.observableArrayList(products));

        // Update the low-stock alert panel
        List<Product> lowStock = productService.getLowStockProducts();
        if (lowStock.isEmpty()) {
            alertPanel.setVisible(false);
            alertPanel.setManaged(false);
        } else {
            alertPanel.setVisible(true);
            alertPanel.setManaged(true);
            alertList.setItems(FXCollections.observableArrayList(
                lowStock.stream()
                    .map(p -> p.getName() + " — only " + p.getCurrentQuantity() + " left (min: " + p.getMinThreshold() + ")")
                    .toList()
            ));
        }

        // Update incoming transfers badge
        int incomingCount = transferService.getIncomingPending().size();
        if (incomingCount > 0) {
            incomingBadge.setText(String.valueOf(incomingCount));
            incomingBadge.setVisible(true);
        } else {
            incomingBadge.setVisible(false);
        }
    }

    // Navigation methods — called by sidebar buttons in dashboard.fxml

    @FXML private void goToStockReceive() { loadScreen("stock_receive.fxml", "Stock Receive"); }
    @FXML private void goToStockDeduct()  { loadScreen("stock_deduct.fxml",  "Stock Deduct"); }
    @FXML private void goToTransfers()    { loadScreen("transfer_stock.fxml","Transfer Stock"); }
    @FXML private void goToIncomingTransfers() { loadScreen("incoming_transfers.fxml", "Incoming Transfers"); }
    @FXML private void goToProducts()     { loadScreen("products.fxml",      "Products"); }
    @FXML private void goToAlerts()       { loadScreen("alerts.fxml",        "Reorder Alerts"); }
    @FXML private void goToReports()      { loadScreen("reports.fxml",       "Reports"); }
    @FXML private void goToUsers()        { loadScreen("users.fxml",         "User Management"); }
    @FXML private void goToSyncLog()      { loadScreen("sync_log.fxml",      "Sync Log"); }

    @FXML
    private void signOut() {
        syncEngine.stop();
        SessionManager.clear();
        loadScreen("/com/nims/views/login.fxml", "NIMS - Login");
    }

    private void loadScreen(String fxmlFile, String title) {
        try {
            String path = fxmlFile.startsWith("/") ? fxmlFile : "/com/nims/views/" + fxmlFile;
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            Stage stage = (Stage) stockTable.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 600));
            stage.setTitle("NIMS - " + title);
        } catch (Exception e) {
            showError("Could not open " + title + ": " + e.getMessage());
        }
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        alert.showAndWait();
    }
}