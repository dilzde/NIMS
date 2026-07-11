module com.nims {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.xerial.sqlitejdbc;
    requires org.postgresql.jdbc;
    requires jbcrypt;
    requires java.sql;

    opens com.nims to javafx.graphics;
    opens com.nims.controller to javafx.fxml;

    exports com.nims;
    exports com.nims.model;
    exports com.nims.service;
    exports com.nims.dao;
    exports com.nims.sync;
    exports com.nims.util;
}