package ui;

import javafx.beans.property.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import model.Bill;
import model.Room;
import service.HotelService;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;

public class MainView extends TabPane {

    private HotelService service;
    private String selectedType = "Single";

    public MainView(HotelService service) {
        this.service = service;

        Tab addRoomTab   = new Tab("Add Room",   createAddRoomPane());
        Tab viewRoomTab  = new Tab("View Rooms", createViewRoomPane());
        Tab bookingTab   = new Tab("Booking",    createBookingPane());
        Tab checkoutTab  = new Tab("Checkout",   createCheckoutPane());
        Tab billingTab   = new Tab("Billing",    createBillingPane());

        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        getTabs().addAll(addRoomTab, viewRoomTab, bookingTab, checkoutTab, billingTab);
    }

    // ── Tab 1: Add Room ───────────────────────────────────────
    private ScrollPane createAddRoomPane() {
        VBox card = new VBox(14);
        card.getStyleClass().add("form-card");
        card.setMaxWidth(460);

        Label title    = new Label("Add New Room");
        title.getStyleClass().add("label");
        Label subtitle = new Label("Fill in the details to register a new room.");
        subtitle.getStyleClass().add("section-subtitle");

        TextField numberField = new TextField();
        numberField.setPromptText("e.g. 101");
        TextField priceField = new TextField();
        priceField.setPromptText("e.g. 1200");

        VBox numberBox = labeledField("Room Number", numberField);
        VBox priceBox  = labeledField("Price / Night (₹)", priceField);

        HBox topRow = new HBox(12, numberBox, priceBox);
        HBox.setHgrow(numberBox, Priority.ALWAYS);
        HBox.setHgrow(priceBox,  Priority.ALWAYS);

        Label typeLabel = new Label("ROOM TYPE");
        typeLabel.getStyleClass().add("field-label");

        String[]    types      = {"Single", "Double", "Suite", "Deluxe"};
        HBox        segmentRow = new HBox(8);
        ToggleGroup tg         = new ToggleGroup();

        for (String type : types) {
            ToggleButton btn = new ToggleButton(type);
            btn.getStyleClass().add("segment-btn");
            btn.setToggleGroup(tg);
            btn.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(btn, Priority.ALWAYS);
            if (type.equals("Single")) {
                btn.setSelected(true);
                btn.getStyleClass().add("selected");
            }
            btn.selectedProperty().addListener((obs, was, isNow) -> {
                if (isNow) { selectedType = type; btn.getStyleClass().add("selected"); }
                else         btn.getStyleClass().remove("selected");
            });
            segmentRow.getChildren().add(btn);
        }

        VBox typeBox = new VBox(6, typeLabel, segmentRow);

        Button addBtn = new Button("Add Room");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setMaxWidth(Double.MAX_VALUE);

        addBtn.setOnAction(e -> {
            try {
                int    number = Integer.parseInt(numberField.getText().trim());
                double price  = Double.parseDouble(priceField.getText().trim());
                service.addRoom(new model.Room(number, selectedType, price));
                showAlert("Room Added", "Room " + number + " (" + selectedType + ") added successfully!");
                numberField.clear();
                priceField.clear();
            } catch (NumberFormatException ex) {
                showAlert("Invalid Input", "Please enter a valid room number and price.");
            }
        });

        card.getChildren().addAll(title, subtitle, topRow, typeBox, addBtn);

        VBox page = new VBox(card);
        page.setAlignment(Pos.TOP_CENTER);
        page.setPadding(new Insets(30, 20, 20, 20));

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");
        return scroll;
    }

    // ── Tab 2: View Rooms ─────────────────────────────────────
    private VBox createViewRoomPane() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(24));

        Label title = new Label("Room Overview");
        title.getStyleClass().add("label");

        Label totalLabel  = new Label("TOTAL ROOMS");
        totalLabel.getStyleClass().add("field-label");
        Label availLabel  = new Label("AVAILABLE");
        availLabel.getStyleClass().add("field-label");
        Label bookedLabel = new Label("BOOKED");
        bookedLabel.getStyleClass().add("field-label");

        Label totalVal  = new Label("0");
        totalVal.getStyleClass().add("stat-value");
        Label availVal  = new Label("0");
        availVal.getStyleClass().add("stat-value-available");
        Label bookedVal = new Label("0");
        bookedVal.getStyleClass().add("stat-value-booked");

        HBox statsRow = new HBox(12,
            statCard(totalLabel, totalVal),
            statCard(availLabel, availVal),
            statCard(bookedLabel, bookedVal));
        statsRow.getChildren().forEach(c -> HBox.setHgrow(c, Priority.ALWAYS));

        TableView<Room> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Room, Integer> numberCol = new TableColumn<>("Room No.");
        numberCol.setCellValueFactory(d ->
            new SimpleIntegerProperty(d.getValue().getRoomNumber()).asObject());

        TableColumn<Room, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getType()));

        TableColumn<Room, Double> priceCol = new TableColumn<>("Price / Night");
        priceCol.setCellValueFactory(d ->
            new SimpleDoubleProperty(d.getValue().getPrice()).asObject());
        priceCol.setCellFactory(col -> new TableCell<>() {
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : "₹" + String.format("%.0f", price));
            }
        });

        TableColumn<Room, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().isBooked() ? "Booked" : "Available"));
        statusCol.setCellFactory(col -> new TableCell<>() {
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) { setGraphic(null); return; }
                Label badge = new Label(status);
                badge.getStyleClass().add(
                    status.equals("Available") ? "badge-available" : "badge-booked");
                setGraphic(badge);
                setText(null);
            }
        });

        TableColumn<Room, Void> actionsCol = new TableColumn<>("Actions");
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn   = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");
            {
                editBtn.getStyleClass().add("edit-button");
                deleteBtn.getStyleClass().add("danger-button");

                editBtn.setOnAction(e -> {
                    Room room = getTableView().getItems().get(getIndex());
                    showEditDialog(room, () -> refreshTable(table, totalVal, availVal, bookedVal));
                });

                deleteBtn.setOnAction(e -> {
                    Room room = getTableView().getItems().get(getIndex());
                    if (room.isBooked()) {
                        showAlert("Cannot Delete", "Room " + room.getRoomNumber() + " is currently booked.");
                        return;
                    }
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                        "Delete Room " + room.getRoomNumber() + "?",
                        ButtonType.YES, ButtonType.NO);
                    confirm.setHeaderText(null);
                    confirm.showAndWait().ifPresent(btn -> {
                        if (btn == ButtonType.YES) {
                            service.deleteRoom(room.getRoomNumber());
                            refreshTable(table, totalVal, availVal, bookedVal);
                        }
                    });
                });
            }
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                HBox box = new HBox(6, editBtn, deleteBtn);
                box.setAlignment(Pos.CENTER);
                setGraphic(box);
            }
        });

        table.getColumns().addAll(numberCol, typeCol, priceCol, statusCol, actionsCol);

        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("ghost-button");
        refreshBtn.setOnAction(e -> refreshTable(table, totalVal, availVal, bookedVal));

        HBox bottomRow = new HBox(refreshBtn);
        bottomRow.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title, statsRow, table, bottomRow);
        return root;
    }

    private void showEditDialog(Room room, Runnable onSave) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Room " + room.getRoomNumber());
        dialog.setHeaderText(null);

        TextField typeField  = new TextField(room.getType());
        TextField priceField = new TextField(String.valueOf(room.getPrice()));

        VBox content = new VBox(12,
            labeledField("Room Type", typeField),
            labeledField("Price / Night (₹)", priceField));
        content.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                try {
                    String newType  = typeField.getText().trim();
                    double newPrice = Double.parseDouble(priceField.getText().trim());
                    service.updateRoom(room.getRoomNumber(), newType, newPrice);
                    onSave.run();
                } catch (NumberFormatException e) {
                    showAlert("Invalid Input", "Please enter a valid price.");
                }
            }
        });
    }

    private void refreshTable(TableView<Room> table, Label totalVal,
                               Label availVal, Label bookedVal) {
        var rooms = service.getRooms();
        table.getItems().setAll(rooms);
        totalVal.setText(String.valueOf(rooms.size()));
        availVal.setText(String.valueOf(rooms.stream().filter(r -> !r.isBooked()).count()));
        bookedVal.setText(String.valueOf(rooms.stream().filter(Room::isBooked).count()));
    }

    // ── Tab 3: Booking ────────────────────────────────────────
    private ScrollPane createBookingPane() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(24));

        Label title    = new Label("Room Booking");
        title.getStyleClass().add("label");
        Label subtitle = new Label("Select an available room, then enter the guest name.");
        subtitle.getStyleClass().add("section-subtitle");

        Label pickLabel = new Label("AVAILABLE ROOMS");
        pickLabel.getStyleClass().add("field-label");

        VBox         roomList           = new VBox(8);
        final int[]  selectedRoomNumber = {-1};
        final VBox[] lastSelected       = {null};

        Button refreshRooms = new Button("Refresh rooms");
        refreshRooms.getStyleClass().add("ghost-button");

        Runnable loadRooms = () -> {
            roomList.getChildren().clear();
            selectedRoomNumber[0] = -1;
            lastSelected[0]       = null;

            var available = service.getAvailableRooms();
            if (available.isEmpty()) {
                Label empty = new Label("No available rooms right now.");
                empty.getStyleClass().add("section-subtitle");
                roomList.getChildren().add(empty);
                return;
            }
            for (Room room : available) {
                VBox card = new VBox(4);
                card.getStyleClass().add("room-card");
                Label numLabel  = new Label("Room " + room.getRoomNumber());
                numLabel.getStyleClass().add("room-number");
                Label metaLabel = new Label(
                    room.getType() + "  ·  ₹" + String.format("%.0f", room.getPrice()) + " / night");
                metaLabel.getStyleClass().add("room-meta");
                card.getChildren().addAll(numLabel, metaLabel);
                card.setOnMouseClicked(e -> {
                    if (lastSelected[0] != null)
                        lastSelected[0].getStyleClass().remove("selected");
                    card.getStyleClass().add("selected");
                    lastSelected[0]       = card;
                    selectedRoomNumber[0] = room.getRoomNumber();
                });
                roomList.getChildren().add(card);
            }
        };

        loadRooms.run();
        refreshRooms.setOnAction(e -> loadRooms.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox roomHeader = new HBox(8, pickLabel, spacer, refreshRooms);
        roomHeader.setAlignment(Pos.CENTER_LEFT);

        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Ramesh Kumar");
        VBox nameBox = labeledField("Guest Name", nameField);

        Button bookBtn = new Button("Book Room");
        bookBtn.getStyleClass().add("primary-button");
        bookBtn.setMaxWidth(Double.MAX_VALUE);

        bookBtn.setOnAction(e -> {
            if (selectedRoomNumber[0] == -1) {
                showAlert("No Room Selected", "Please select a room.");
                return;
            }
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                showAlert("Missing Name", "Please enter the guest name.");
                return;
            }
            boolean ok = service.bookRoom(selectedRoomNumber[0], name);
            showAlert(ok ? "Booked!" : "Error",
                ok ? "Room " + selectedRoomNumber[0] + " booked for " + name + "."
                   : "Booking failed. Room may already be booked.");
            if (ok) { nameField.clear(); loadRooms.run(); }
        });

        root.getChildren().addAll(title, subtitle, roomHeader, roomList, nameBox, bookBtn);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");
        return scroll;
    }

    // ── Tab 4: Checkout ───────────────────────────────────────
    private ScrollPane createCheckoutPane() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(24));

        Label title    = new Label("Checkout");
        title.getStyleClass().add("label");
        Label subtitle = new Label("Select a booked room to checkout and generate a bill.");
        subtitle.getStyleClass().add("section-subtitle");

        Label pickLabel = new Label("BOOKED ROOMS");
        pickLabel.getStyleClass().add("field-label");

        VBox         roomList           = new VBox(8);
        final int[]  selectedRoomNumber = {-1};
        final VBox[] lastSelected       = {null};

        Button refreshRooms = new Button("Refresh rooms");
        refreshRooms.getStyleClass().add("ghost-button");

        Runnable loadBookedRooms = () -> {
            roomList.getChildren().clear();
            selectedRoomNumber[0] = -1;
            lastSelected[0]       = null;

            var booked = service.getRooms().stream()
                    .filter(Room::isBooked)
                    .toList();

            if (booked.isEmpty()) {
                Label empty = new Label("No rooms are currently booked.");
                empty.getStyleClass().add("section-subtitle");
                roomList.getChildren().add(empty);
                return;
            }

            for (Room room : booked) {
                VBox card = new VBox(6);
                card.getStyleClass().add("room-card");

                Label numLabel = new Label("Room " + room.getRoomNumber());
                numLabel.getStyleClass().add("room-number");

                // Show guest name and check-in date on the card
                String guest   = service.getGuestName(room.getRoomNumber());
                LocalDate checkIn = service.getCheckInDate(room.getRoomNumber());
                long nightsSoFar  = java.time.temporal.ChronoUnit.DAYS.between(checkIn, LocalDate.now());
                if (nightsSoFar < 1) nightsSoFar = 1;

                Label metaLabel = new Label(
                    room.getType() + "  ·  ₹" + String.format("%.0f", room.getPrice()) + " / night");
                metaLabel.getStyleClass().add("room-meta");

                Label guestLabel = new Label(
                    "Guest: " + guest + "  ·  Check-in: " + checkIn + "  ·  " + nightsSoFar + " night(s) so far");
                guestLabel.getStyleClass().add("section-subtitle");

                card.getChildren().addAll(numLabel, metaLabel, guestLabel);

                card.setOnMouseClicked(e -> {
                    if (lastSelected[0] != null)
                        lastSelected[0].getStyleClass().remove("selected");
                    card.getStyleClass().add("selected");
                    lastSelected[0]       = card;
                    selectedRoomNumber[0] = room.getRoomNumber();
                });

                roomList.getChildren().add(card);
            }
        };

        loadBookedRooms.run();
        refreshRooms.setOnAction(e -> loadBookedRooms.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox roomHeader = new HBox(8, pickLabel, spacer, refreshRooms);
        roomHeader.setAlignment(Pos.CENTER_LEFT);

        Button checkoutBtn = new Button("Checkout & Generate Bill");
        checkoutBtn.getStyleClass().add("primary-button");
        checkoutBtn.setMaxWidth(Double.MAX_VALUE);

        checkoutBtn.setOnAction(e -> {
            if (selectedRoomNumber[0] == -1) {
                showAlert("No Room Selected", "Please select a booked room from the list.");
                return;
            }
            Bill bill = service.generateBill(selectedRoomNumber[0], LocalDate.now());
            service.checkoutRoom(selectedRoomNumber[0]);
            showBillDialog(bill);
            loadBookedRooms.run();
        });

        root.getChildren().addAll(title, subtitle, roomHeader, roomList, checkoutBtn);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");
        return scroll;
    }

    // ── Tab 5: Billing ────────────────────────────────────────
    private VBox createBillingPane() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(24));

        Label title = new Label("Billing History");
        title.getStyleClass().add("label");

        TableView<Bill> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Bill, Integer> idCol = new TableColumn<>("Bill #");
        idCol.setCellValueFactory(d ->
            new SimpleIntegerProperty(d.getValue().getBillId()).asObject());

        TableColumn<Bill, String> guestCol = new TableColumn<>("Guest");
        guestCol.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getGuestName()));

        TableColumn<Bill, Integer> roomCol = new TableColumn<>("Room");
        roomCol.setCellValueFactory(d ->
            new SimpleIntegerProperty(d.getValue().getRoomNumber()).asObject());

        TableColumn<Bill, String> nightsCol = new TableColumn<>("Nights");
        nightsCol.setCellValueFactory(d ->
            new SimpleStringProperty(String.valueOf(d.getValue().getNights())));

        TableColumn<Bill, String> amountCol = new TableColumn<>("Total");
        amountCol.setCellValueFactory(d ->
            new SimpleStringProperty("₹" + String.format("%.0f", d.getValue().getTotalAmount())));

        TableColumn<Bill, String> statusCol = new TableColumn<>("Payment");
        statusCol.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getPaymentStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) { setGraphic(null); return; }
                Label badge = new Label(status);
                badge.getStyleClass().add(status.equals("PAID") ? "badge-paid" : "badge-unpaid");
                setGraphic(badge);
                setText(null);
            }
        });

        TableColumn<Bill, Void> actionsCol = new TableColumn<>("Actions");
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button payBtn    = new Button("Mark Paid");
            private final Button exportBtn = new Button("Export");
            {
                payBtn.getStyleClass().add("primary-button");
                exportBtn.getStyleClass().add("ghost-button");

                payBtn.setOnAction(e -> {
                    Bill bill = getTableView().getItems().get(getIndex());
                    if (bill.getPaymentStatus().equals("PAID")) {
                        showAlert("Already Paid", "This bill is already marked as paid.");
                        return;
                    }
                    service.markAsPaid(bill.getBillId());
                    getTableView().getItems().setAll(service.getBills());
                });

                exportBtn.setOnAction(e -> {
                    Bill bill = getTableView().getItems().get(getIndex());
                    exportBillToFile(bill);
                });
            }
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                HBox box = new HBox(6, payBtn, exportBtn);
                box.setAlignment(Pos.CENTER);
                setGraphic(box);
            }
        });

        table.getColumns().addAll(idCol, guestCol, roomCol, nightsCol, amountCol, statusCol, actionsCol);
        table.getItems().setAll(service.getBills());

        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("ghost-button");
        refreshBtn.setOnAction(e -> table.getItems().setAll(service.getBills()));

        HBox bottomRow = new HBox(refreshBtn);
        bottomRow.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title, table, bottomRow);
        return root;
    }

    // ── Bill dialog shown after checkout ──────────────────────
    private void showBillDialog(Bill bill) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Bill Generated");
        dialog.setHeaderText(null);

        VBox content = new VBox(10);
        content.setPadding(new Insets(10));
        content.getStyleClass().add("bill-card");
        content.setMaxWidth(360);

        Label heading = new Label("Invoice");
        heading.getStyleClass().add("label");

        Label total = new Label("₹" + String.format("%.0f", bill.getTotalAmount()));
        total.getStyleClass().add("bill-total");

        content.getChildren().addAll(
            heading, total,
            infoRow("Guest",     bill.getGuestName()),
            infoRow("Room",      String.valueOf(bill.getRoomNumber())),
            infoRow("Check-in",  bill.getCheckIn().toString()),
            infoRow("Check-out", bill.getCheckOut().toString()),
            infoRow("Nights",    String.valueOf(bill.getNights())),
            infoRow("Status",    bill.getPaymentStatus())
        );

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.OK);
        dialog.showAndWait();
    }

    private HBox infoRow(String key, String value) {
        Label k = new Label(key + ":"); k.getStyleClass().add("field-label"); k.setMinWidth(80);
        Label v = new Label(value);     v.getStyleClass().add("section-subtitle");
        return new HBox(8, k, v);
    }

    // ── Export bill to text file ──────────────────────────────
    private void exportBillToFile(Bill bill) {
        String fileName = "bill_" + bill.getBillId() + "_room" + bill.getRoomNumber() + ".txt";
        String content  = String.format("""
            ============================================
                     HOTEL MANAGEMENT SYSTEM
                          INVOICE
            ============================================
            Bill No.   : %d
            Guest Name : %s
            Room No.   : %d
            Check-in   : %s
            Check-out  : %s
            Nights     : %d
            --------------------------------------------
            Total Amount : Rs. %.0f
            Payment      : %s
            ============================================
            """,
            bill.getBillId(), bill.getGuestName(), bill.getRoomNumber(),
            bill.getCheckIn(), bill.getCheckOut(), bill.getNights(),
            bill.getTotalAmount(), bill.getPaymentStatus());

        try (FileWriter fw = new FileWriter(fileName)) {
            fw.write(content);
            showAlert("Exported", "Bill saved as: " + fileName);
        } catch (IOException e) {
            showAlert("Export Failed", "Could not write file: " + e.getMessage());
        }
    }

    // ── Shared helpers ────────────────────────────────────────
    private VBox labeledField(String labelText, TextField field) {
        Label lbl = new Label(labelText.toUpperCase());
        lbl.getStyleClass().add("field-label");
        return new VBox(5, lbl, field);
    }

    private VBox statCard(Label label, Label value) {
        VBox card = new VBox(4, label, value);
        card.getStyleClass().add("stat-card");
        return card;
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}