package ua.contactledger;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import java.nio.file.Path;
import java.text.Collator;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.BooleanSupplier;

public final class LedgerController {
    @FXML private TextField search;
    @FXML private TableView<Contact> entries;
    @FXML private TableColumn<Contact, String> names, phones;
    @FXML private Label count, status, tableEmpty;
    @FXML private Button add, edit, delete;
    @FXML private HBox actions;
    private final List<Contact> items = new ArrayList<>();
    private final LedgerStore store = new LedgerStore(Path.of(System.getProperty("ledger.file",
            Path.of(System.getProperty("user.home"), ".contact-ledger", "contacts.tsv").toString())));

    @FXML private void initialize() {
        names.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().name()));
        phones.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().phone()));
        entries.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        entries.getSelectionModel().selectedItemProperty().addListener((obs, before, after) -> show(after));
        search.textProperty().addListener((obs, before, after) -> {
            var current = selected();
            status.setText("");
            refresh(current == null ? null : current.id());
        });
        try { items.addAll(store.read()); }
        catch (IOException e) {
            add.setDisable(true); edit.setDisable(true); delete.setDisable(true);
            status.setText("Не вдалося відкрити файл контактів.");
        }
        refresh(null);
    }

    @FXML private void searchKeys(KeyEvent event) {
        if (event.getCode() == KeyCode.ESCAPE && !search.getText().isEmpty()) {
            search.clear(); event.consume();
        }
    }

    @FXML private void addContact() { editForm(null); }
    @FXML private void editContact() { if (selected() != null) editForm(selected()); }

    @FXML private void removeContact() {
        var record = selected();
        if (record == null) return;
        dialog("/delete-contact.fxml", "Видалення контакту", new DeleteForm(record.name(), () -> {
            var next = new ArrayList<>(items);
            next.remove(record);
            if (!write(next)) return false;
            refresh(null); status.setText("Контакт видалено."); return true;
        }));
    }

    private void editForm(Contact original) {
        dialog("/contact-form.fxml", original == null ? "Новий контакт" : "Редагування контакту",
                new ContactForm(original, updated -> {
            var next = new ArrayList<>(items);
            next.removeIf(c -> c.id().equals(updated.id())); next.add(updated);
            if (!write(next)) return false;
            search.clear(); refresh(updated.id());
            status.setText("Контакт збережено."); return true;
        }));
    }

    private void dialog(String layout, String title, Object controller) {
        try {
            var loader = new FXMLLoader(LedgerApp.class.getResource(layout));
            loader.setController(controller);
            var window = new Stage();
            window.initOwner(entries.getScene().getWindow());
            window.initModality(Modality.WINDOW_MODAL);
            window.setTitle(title);
            window.setScene(new Scene(loader.load(), 410, -1));
            window.setResizable(false);
            window.show();
        } catch (IOException e) { status.setText("Не вдалося відкрити форму."); }
    }

    private Contact selected() { return entries.getSelectionModel().getSelectedItem(); }

    private void refresh(UUID preferred) {
        var order = Collator.getInstance(Locale.forLanguageTag("uk"));
        var list = items.stream().filter(c -> c.matches(search.getText()))
                .sorted((a,b) -> order.compare(a.name(), b.name())).toList();
        entries.getSelectionModel().clearSelection(); entries.getItems().setAll(list);
        tableEmpty.setText(items.isEmpty() ? "Контактів поки немає" : "Нічого не знайдено");
        count.setText("Кількість записів: " + list.size());
        if (preferred != null) list.stream().filter(c -> c.id().equals(preferred)).findFirst()
                .ifPresent(entries.getSelectionModel()::select);
        show(selected());
    }

    private void show(Contact record) {
        boolean visible = record != null;
        actions.setVisible(visible); actions.setManaged(visible);
    }

    private boolean write(List<Contact> next) {
        try { store.write(next); }
        catch (IOException e) { return false; }
        items.clear(); items.addAll(next); return true;
    }

    public static final class ContactForm {
        @FXML private Label heading, error;
        @FXML private TextField name, phone;
        private final Contact original;
        private final Predicate<Contact> saveAction;

        ContactForm(Contact original, Predicate<Contact> saveAction) {
            this.original = original; this.saveAction = saveAction;
        }

        @FXML private void initialize() {
            if (original != null) {
                heading.setText("Редагування контакту");
                name.setText(original.name()); phone.setText(original.phone());
            }
            error.managedProperty().bind(error.visibleProperty());
        }

        @FXML private void save() {
            if (name.getText().isBlank()) { fail("Введи ім’я контакту."); name.requestFocus(); return; }
            // Keep legacy fields intact without showing them in the form.
            var record = new Contact(original == null ? UUID.randomUUID() : original.id(), name.getText(), phone.getText(),
                    original == null ? "" : original.email(), original == null ? "" : original.address(),
                    original == null ? "" : original.notes());
            if (saveAction.test(record)) close();
            else fail("Не вдалося зберегти контакт.");
        }

        private void fail(String message) {
            error.setText(message); error.setVisible(true); window().sizeToScene();
        }
        private Stage window() { return (Stage) name.getScene().getWindow(); }
        @FXML private void close() { window().close(); }
    }

    public static final class DeleteForm {
        @FXML private Label prompt, error;
        private final String name;
        private final BooleanSupplier remove;
        DeleteForm(String name, BooleanSupplier remove) { this.name = name; this.remove = remove; }

        @FXML private void initialize() {
            prompt.setText("Видалити контакт «" + name + "»?");
            error.managedProperty().bind(error.visibleProperty());
        }
        @FXML private void delete() {
            if (remove.getAsBoolean()) close();
            else { error.setVisible(true); window().sizeToScene(); }
        }
        private Stage window() { return (Stage) prompt.getScene().getWindow(); }
        @FXML private void close() { window().close(); }
    }
}
