module com.example.societysim {
    requires org.joml;
    requires org.lwjgl.stb;
    requires org.lwjgl.glfw;
    requires org.lwjgl.opengl;
    requires junit;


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
    exports com.example.societysim.ai;
    opens com.example.societysim.ai to javafx.fxml;
    exports com.example.societysim.ai.behaviors;
    opens com.example.societysim.ai.behaviors to javafx.fxml;
    exports com.example.societysim.world;
    opens com.example.societysim.world to javafx.fxml;
    exports com.example.societysim.items;
    opens com.example.societysim.items to javafx.fxml;
    exports com.example.societysim.ui;
    opens com.example.societysim.ui to javafx.fxml;
    exports com.example.societysim.objects;
    opens com.example.societysim.objects to javafx.fxml;
}