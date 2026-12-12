module org.example.ungdungchat {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires java.logging;
    requires java.prefs;
    requires com.google.gson;
    requires org.mongodb.driver.sync.client;
    requires org.mongodb.bson;
    requires org.mongodb.driver.core;
    requires jbcrypt;
    requires webcam.capture;

    // Cho phép JavaFX FXMLLoader và Gson truy cập các package qua reflection
    opens org.example.ungdungchat.client.ui to javafx.fxml, com.google.gson;
    opens org.example.ungdungchat.client.ui.dialogs to javafx.fxml;
    opens org.example.ungdungchat.client.ui.widgets to javafx.fxml;
    opens org.example.ungdungchat.server.ui to javafx.fxml;
    opens org.example.ungdungchat.shared.model to com.google.gson, javafx.fxml, javafx.base;
    opens org.example.ungdungchat.shared.protocol to com.google.gson, javafx.fxml;
    opens org.example.ungdungchat.server.db to com.google.gson;

    // Xuất các package dùng nội bộ và kiểm thử
    exports org.example.ungdungchat.client.ui;
    exports org.example.ungdungchat.client.ui.dialogs;
    exports org.example.ungdungchat.client.ui.widgets;
    exports org.example.ungdungchat.client.ui.theme;
    exports org.example.ungdungchat.client.net;
    exports org.example.ungdungchat.client.media;

    exports org.example.ungdungchat.server.ui;
    exports org.example.ungdungchat.server.net;
    exports org.example.ungdungchat.server.handler;
    exports org.example.ungdungchat.server.db;
    exports org.example.ungdungchat.server.security;

    exports org.example.ungdungchat.shared.model;
    exports org.example.ungdungchat.shared.protocol;
}
