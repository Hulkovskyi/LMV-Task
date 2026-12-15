package ua.contactledger;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.io.IOException;
import java.nio.file.Path;
import java.text.Collator;
import java.util.*;

public final class LedgerApp extends Application {
    private final TextField search = new TextField();
    private final ListView<Contact> entries = new ListView<>(FXCollections.observableArrayList());
    private final Label count = new Label();
    private final Label status = new Label();
    private final VBox workspace = new VBox(15);
    private final Button add = action("Новий контакт", "accent");
    private final List<Contact> all = new ArrayList<>();
    private final LedgerStore store = new LedgerStore(Path.of(System.getProperty("ledger.file",
            Path.of(System.getProperty("user.home"), ".contact-ledger", "contacts.tsv").toString())));
    private Stage owner;
    private boolean editing, updating, locked;
    private UUID selected;

    public static void main(String[] args) { launch(args); }

    @Override public void start(Stage stage) {
        owner = stage;
        try { all.addAll(store.read()); }
        catch (IOException e) { locked = true; add.setDisable(true); info("Не вдалося прочитати дані. Файл не буде перезаписано."); }

        var sidebar = new VBox(13);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(318);
        var title = label("Адресна книга", "app-title");
        count.getStyleClass().add("count");
        search.setPromptText("Ім’я, телефон або пошта");
        search.setAccessibleText("Пошук контактів");
        entries.setAccessibleText("Список контактів");
        entries.setCellFactory(list -> new ContactCell());
        VBox.setVgrow(entries, Priority.ALWAYS);
        add.setMaxWidth(Double.MAX_VALUE);
        sidebar.getChildren().addAll(title, search, entries, count, add);

        var outer = new BorderPane();
        outer.setLeft(sidebar);
        workspace.getStyleClass().add("workspace");
        var surface = new ScrollPane(workspace);
        surface.setFitToWidth(true);
        surface.setFitToHeight(true);
        surface.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        surface.getStyleClass().add("surface");
        outer.setCenter(surface);
        var page = new Scene(outer, 960, 610);
        page.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/ledger.css")).toExternalForm());
        stage.setTitle("Адресна книга");
        stage.setScene(page);
        stage.setMinWidth(760);
        stage.setMinHeight(520);

        search.textProperty().addListener((o, a, b) -> refresh(selected));
        entries.getSelectionModel().selectedItemProperty().addListener((o, old, next) -> {
            if (!updating && !editing) show(next);
        });
        add.setOnAction(e -> editor(null));
        page.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN), () -> {
            if (!editing) search.requestFocus();
        });
        page.getAccelerators().put(new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN), () -> {
            if (!locked && !editing) editor(null);
        });

        refresh(null);
        stage.show();
    }

    private void refresh(UUID desired) {
        updating = true;
        var order = Collator.getInstance(Locale.forLanguageTag("uk-UA"));
        var found = all.stream().filter(c -> c.matches(search.getText()))
                .sorted((a, b) -> order.compare(a.name(), b.name())).toList();
        entries.getItems().setAll(found);
        entries.setPlaceholder(label(all.isEmpty() ? "Контактів ще немає" : "Нічого не знайдено", "list-empty"));
        int index = -1;
        if (desired != null) {
            for (int i = 0; i < found.size(); i++) if (found.get(i).id().equals(desired)) { index = i; break; }
        }
        if (index < 0 && !found.isEmpty()) index = 0;
        if (index >= 0) entries.getSelectionModel().select(index);
        else entries.getSelectionModel().clearSelection();
        updating = false;
        count.setText("Показано " + found.size() + " з " + all.size());
        if (!editing) show(entries.getSelectionModel().getSelectedItem());
    }

    private void show(Contact contact) {
        selected = contact == null ? null : contact.id();
        if (contact == null) {
            String caption = locked ? "Не вдалося відкрити адресну книгу" :
                    all.isEmpty() ? "Додай перший контакт" : "Немає збігів";
            String detail = locked ? "Перевір файл даних і перезапусти програму." :
                    all.isEmpty() ? "Ім’я, номер і решта деталей зберігатимуться на цьому комп’ютері." :
                    "Спробуй інше ім’я, номер або адресу пошти.";
            workspace.getChildren().setAll(label(caption, "page-title"), label(detail, "muted"), status);
            return;
        }
        var edit = action("Редагувати", "outline");
        var remove = action("Видалити", "danger");
        edit.setDisable(locked);
        remove.setDisable(locked);
        edit.setOnAction(e -> editor(contact));
        remove.setOnAction(e -> confirmRemoval(contact));
        var buttons = new HBox(10, edit, remove);
        var facts = new VBox();
        facts.getStyleClass().add("facts");
        facts.getChildren().addAll(fact("Телефон", contact.phone()), fact("Електронна пошта", contact.email()),
                fact("Адреса", contact.address()), fact("Примітки", contact.notes()));
        workspace.getChildren().setAll(label(contact.name(), "page-title"), buttons, facts, status);
    }

    private void editor(Contact current) {
        if (locked || editing) return;
        editing = true;
        entries.setDisable(true);
        search.setDisable(true);
        add.setDisable(true);
        var name = input(current == null ? "" : current.name(), "Наприклад, Олена Коваль");
        var phone = input(current == null ? "" : current.phone(), "+380");
        var email = input(current == null ? "" : current.email(), "");
        var address = input(current == null ? "" : current.address(), "");
        var notes = new TextArea(current == null ? "" : current.notes());
        notes.setWrapText(true);
        notes.setPrefRowCount(2);
        var error = label("", "error");
        error.setVisible(false);
        error.managedProperty().bind(error.visibleProperty());
        var save = action("Зберегти", "accent");
        var cancel = action("Скасувати", "outline");
        save.setDefaultButton(true);
        cancel.setCancelButton(true);
        cancel.setOnAction(e -> leaveEditor(selected, ""));
        save.setOnAction(e -> {
            if (name.getText().isBlank()) { error.setText("Введи ім’я контакту."); error.setVisible(true); name.requestFocus(); return; }
            if (!email.getText().isBlank() && !email.getText().strip().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                error.setText("Перевір адресу електронної пошти."); error.setVisible(true); email.requestFocus(); return;
            }
            var c = new Contact(current == null ? UUID.randomUUID() : current.id(), name.getText(),
                    phone.getText(), email.getText(), address.getText(), notes.getText());
            var next = new ArrayList<>(all);
            next.removeIf(old -> old.id().equals(c.id()));
            next.add(c);
            if (persist(next)) {
                search.clear();
                leaveEditor(c.id(), "Контакт збережено.");
            } else { error.setText("Не вдалося зберегти контакт. Перевір доступ до папки даних."); error.setVisible(true); }
        });
        var form = new VBox(10, field("Ім’я (обов’язково)", name), field("Телефон", phone),
                field("Електронна пошта", email), field("Адреса", address), field("Примітки", notes),
                error, new HBox(10, save, cancel));
        form.setMaxWidth(530);
        workspace.getChildren().setAll(label(current == null ? "Новий контакт" : "Редагування контакту", "page-title"), form);
        name.requestFocus();
    }

    private void leaveEditor(UUID id, String message) {
        editing = false;
        entries.setDisable(false);
        search.setDisable(false);
        add.setDisable(false);
        info(message);
        refresh(id);
    }

    private void confirmRemoval(Contact c) {
        var yes = new ButtonType("Видалити", ButtonBar.ButtonData.OK_DONE);
        var no = new ButtonType("Скасувати", ButtonBar.ButtonData.CANCEL_CLOSE);
        var dialog = new Alert(Alert.AlertType.CONFIRMATION, "Видалити контакт «" + c.name() + "»? Цю дію не можна скасувати.", no, yes);
        dialog.setTitle("Видалення контакту");
        dialog.setHeaderText(null);
        dialog.initOwner(owner);
        if (dialog.showAndWait().orElse(no) != yes) return;
        var next = new ArrayList<>(all);
        next.remove(c);
        if (persist(next)) { info("Контакт видалено."); refresh(null); }
        else info("Не вдалося видалити контакт. Дані залишилися без змін.");
    }

    private boolean persist(List<Contact> next) {
        try { store.write(next); }
        catch (IOException e) { return false; }
        all.clear();
        all.addAll(next);
        return true;
    }

    private void info(String message) {
        status.getStyleClass().setAll("label", "muted");
        status.setText(message);
        status.setWrapText(true);
    }

    private static VBox fact(String title, String value) {
        var row = new VBox(4, label(title, "field-caption"), label(value.isBlank() ? "Не вказано" : value, value.isBlank() ? "muted" : "fact-value"));
        row.getStyleClass().add("fact");
        return row;
    }

    private static VBox field(String title, Control input) {
        var label = label(title, "field-caption");
        label.setLabelFor(input);
        return new VBox(4, label, input);
    }

    private static TextField input(String text, String hint) {
        var box = new TextField(text);
        box.setPromptText(hint);
        return box;
    }

    private static Label label(String text, String style) {
        var label = new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
    }

    private static Button action(String text, String style) {
        var button = new Button(text);
        button.getStyleClass().add(style);
        return button;
    }

    private static final class ContactCell extends ListCell<Contact> {
        @Override protected void updateItem(Contact contact, boolean empty) {
            super.updateItem(contact, empty);
            setText(null);
            if (empty || contact == null) { setGraphic(null); setAccessibleText(null); return; }
            var first = new Label(contact.name());
            first.getStyleClass().add("row-name");
            var second = new Label(!contact.phone().isEmpty() ? contact.phone() :
                    !contact.email().isEmpty() ? contact.email() : "Без номера й пошти");
            second.getStyleClass().add("row-sub");
            setGraphic(new VBox(3, first, second));
            setAccessibleText(first.getText() + ", " + second.getText());
        }
    }
}
