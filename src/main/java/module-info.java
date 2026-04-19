module com.example.sn3_nihadajdaroski {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.example.sn3_nihadajdaroski to javafx.fxml;
    exports com.example.sn3_nihadajdaroski;
}