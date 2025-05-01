module com.example.societysim {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.example.societysim to javafx.fxml;
    exports com.example.societysim;
    exports com.example.societysim.tasks;
    opens com.example.societysim.tasks to javafx.fxml;
    exports com.example.societysim.entity;
    opens com.example.societysim.entity to javafx.fxml;
    exports com.example.societysim.engine;
    opens com.example.societysim.engine to javafx.fxml;
    exports com.example.societysim.buildings;
    opens com.example.societysim.buildings to javafx.fxml;
}