package com.nims.service;

import com.nims.dao.ReportDAO;
import com.nims.dao.ReportDAO.ReportRow;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

public class ReportService {

    private final ReportDAO reportDAO = new ReportDAO();

    /** Get transactions between two dates */
    public List<ReportRow> getReport(LocalDate from, LocalDate to) {
        try {
            return reportDAO.getByDateRange(from.toString(), to.toString());
        } catch (Exception e) {
            throw new RuntimeException("Could not generate report: " + e.getMessage());
        }
    }

    /**
     * Export the report rows to a CSV file in the user's Documents folder.
     * Returns the file path so the controller can show it to the user.
     */
    public String exportToCsv(List<ReportRow> rows) {
        String home = System.getProperty("user.home");
        String filePath = home + "\\Documents\\nims_report_" + LocalDate.now() + ".csv";

        try (FileWriter fw = new FileWriter(filePath)) {
            // Write the header row
            fw.write("Product,SKU,Type,Quantity,Notes,Performed By,Timestamp,Sync Status\n");

            // Write each data row
            for (ReportRow row : rows) {
                fw.write(String.format("\"%s\",\"%s\",\"%s\",%d,\"%s\",\"%s\",\"%s\",\"%s\"\n",
                    row.productName, row.sku, row.txnType, row.quantity,
                    row.notes, row.performedBy, row.timestamp, row.syncStatus));
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not export CSV: " + e.getMessage());
        }
        return filePath;
    }
}