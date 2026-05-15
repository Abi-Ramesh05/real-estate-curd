package syllabus_excersise;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class RealEstateApp extends Application {

    private final String DB_URL = "jdbc:mysql://localhost:3306/realestate";
    private final String USER = "root";
    private final String PASS = "ra2ab7th18mysql";

    private BorderPane mainLayout;
    private TableView<Property> tableView;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Real Estate Management System");

        // Create main layout
        mainLayout = new BorderPane();
        
        // Initialize TableView
        tableView = new TableView<>();
        initializeTableView();

        // Create navigation buttons
        Button searchButton = new Button("Search Property");
        Button addButton = new Button("Add Property");
        Button showButton = new Button("Show All Properties");
        Button deletePropertyButton = new Button("Delete Selected Property");

        // Action handlers for buttons
        searchButton.setOnAction(e -> showSearchUI());
        addButton.setOnAction(e -> showAddPropertyUI());
        showButton.setOnAction(e -> showAllPropertiesUI());
        deletePropertyButton.setOnAction(e -> deleteSelectedProperty());

        // Create navigation layout
        VBox navLayout = new VBox(10);
        navLayout.setPadding(new Insets(10));
        navLayout.getChildren().addAll(searchButton, addButton, showButton, deletePropertyButton);
        
        // Set navigation layout to the left side of the BorderPane
        mainLayout.setLeft(navLayout);

        // Set initial content
        showAllPropertiesUI(); // Show all properties by default

        // Set the scene
        Scene scene = new Scene(mainLayout, 800, 600);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void initializeTableView() {
        TableColumn<Property, String> titleColumn = new TableColumn<>("Title");
        titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        TableColumn<Property, String> descriptionColumn = new TableColumn<>("Description");
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        TableColumn<Property, Double> priceColumn = new TableColumn<>("Price");
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        TableColumn<Property, String> locationColumn = new TableColumn<>("Location");
        locationColumn.setCellValueFactory(new PropertyValueFactory<>("location"));
        TableColumn<Property, Integer> agentIdColumn = new TableColumn<>("Agent ID");
        agentIdColumn.setCellValueFactory(new PropertyValueFactory<>("agentId"));

        tableView.getColumns().addAll(titleColumn, descriptionColumn, priceColumn, locationColumn, agentIdColumn);
    }

    private void showSearchUI() {
        VBox searchLayout = new VBox(10);
        Label searchLabel = new Label("Enter Estate Name to Search:");
        TextField estateNameField = new TextField();
        Button searchPropertyButton = new Button("Search");
        Label searchResultLabel = new Label();

        searchPropertyButton.setOnAction(e -> {
            String estateName = estateNameField.getText();
            if (!estateName.isEmpty()) {
                String propertyDetails = searchPropertyByName(estateName);
                searchResultLabel.setText(propertyDetails);
            } else {
                searchResultLabel.setText("Please enter a valid estate name.");
            }
        });

        searchLayout.setPadding(new Insets(20));
        searchLayout.getChildren().addAll(searchLabel, estateNameField, searchPropertyButton, searchResultLabel);

        // Set the search layout in the center of the BorderPane
        mainLayout.setCenter(searchLayout);
    }

    private void showAddPropertyUI() {
        VBox addLayout = new VBox(10);
        Label addLabel = new Label("Add New Property:");
        TextField addTitleField = new TextField();
        addTitleField.setPromptText("Title");
        TextArea addDescriptionField = new TextArea();
        addDescriptionField.setPromptText("Description");
        TextField addPriceField = new TextField();
        addPriceField.setPromptText("Price");
        TextField addLocationField = new TextField();
        addLocationField.setPromptText("Location");
        TextField addAgentIdField = new TextField();
        addAgentIdField.setPromptText("Agent ID");
        Button addPropertyButton = new Button("Add Property");

        addPropertyButton.setOnAction(e -> {
            String title = addTitleField.getText();
            String description = addDescriptionField.getText();
            String price = addPriceField.getText();
            String location = addLocationField.getText();
            String agentId = addAgentIdField.getText();

            if (!title.isEmpty() && !price.isEmpty() && !location.isEmpty() && !agentId.isEmpty()) {
                // Confirm before adding
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to add this property?");
                alert.setTitle("Confirmation");
                alert.setHeaderText(null);
                alert.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        try {
                            addProperty(title, description, Double.parseDouble(price), location, Integer.parseInt(agentId));
                            showAlert("Success", "Property added successfully.");
                            loadPropertiesIntoTable(); // Refresh the table to show the added property
                        } catch (NumberFormatException ex) {
                            showAlert("Error", "Price and Agent ID must be numeric.");
                        }
                    }
                });
            } else {
                showAlert("Error", "Please fill in all fields to add a property.");
            }
        });

        addLayout.setPadding(new Insets(20));
        addLayout.getChildren().addAll(addLabel, addTitleField, addDescriptionField, addPriceField, addLocationField, addAgentIdField, addPropertyButton);

        // Set the add layout in the center of the BorderPane
        mainLayout.setCenter(addLayout);
    }

    private void showAllPropertiesUI() {
        VBox showLayout = new VBox(10);
        loadPropertiesIntoTable();

        showLayout.setPadding(new Insets(20));
        showLayout.getChildren().addAll(tableView);

        // Set the properties table in the center of the BorderPane
        mainLayout.setCenter(showLayout);
    }

    private void deleteSelectedProperty() {
        Property selectedProperty = tableView.getSelectionModel().getSelectedItem();
        if (selectedProperty != null) {
            // Confirm before deleting
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this property?");
            alert.setTitle("Confirmation");
            alert.setHeaderText(null);
            alert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    deleteProperty(selectedProperty.getTitle()); // Use title as unique identifier
                    showAlert("Success", "Property deleted successfully.");
                    loadPropertiesIntoTable(); // Refresh the table after deletion
                }
            });
        } else {
            showAlert("Error", "Please select a property to delete.");
        }
    }

    private void deleteProperty(String title) {
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            String sql = "DELETE FROM properties WHERE title = ?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, title);
            pstmt.executeUpdate();
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private String searchPropertyByName(String estateName) {
        StringBuilder result = new StringBuilder();
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            String sql = "SELECT title, description, price, location, agent_id FROM properties WHERE title = ?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, estateName);

            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                result.append("Title: ").append(rs.getString("title")).append("\n");
                result.append("Description: ").append(rs.getString("description")).append("\n");
                result.append("Price: ").append(rs.getDouble("price")).append("\n");
                result.append("Location: ").append(rs.getString("location")).append("\n");
                result.append("Agent ID: ").append(rs.getInt("agent_id")).append("\n");
            } else {
                result.append("No property found with the given estate name.");
            }
        } catch (Exception e) {
            result.append("Error: ").append(e.getMessage());
        }
        return result.toString();
    }

    private void addProperty(String title, String description, double price, String location, int agentId) {
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            String sql = "INSERT INTO properties (title, description, price, location, agent_id) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, title);
            pstmt.setString(2, description);
            pstmt.setDouble(3, price);
            pstmt.setString(4, location);
            pstmt.setInt(5, agentId);
            pstmt.executeUpdate();
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void loadPropertiesIntoTable() {
        List<Property> properties = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            String sql = "SELECT title, description, price, location, agent_id FROM properties";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                properties.add(new Property(rs.getString("title"), rs.getString("description"), rs.getDouble("price"), rs.getString("location"), rs.getInt("agent_id")));
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
        tableView.getItems().clear();
        tableView.getItems().addAll(properties);
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Property class should have corresponding fields and methods
    public class Property {
        private String title;
        private String description;
        private double price;
        private String location;
        private int agentId;

        public Property(String title, String description, double price, String location, int agentId) {
            this.title = title;
            this.description = description;
            this.price = price;
            this.location = location;
            this.agentId = agentId;
        }

        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public double getPrice() { return price; }
        public String getLocation() { return location; }
        public int getAgentId() { return agentId; }
    }
}
