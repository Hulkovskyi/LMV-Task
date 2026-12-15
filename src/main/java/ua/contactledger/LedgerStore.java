package ua.contactledger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

final class LedgerStore {
    private static final String HEADER = "CONTACT-LEDGER\t1";
    private final Path file;

    LedgerStore(Path file) { this.file = file.toAbsolutePath(); }

    List<Contact> read() throws IOException {
        List<String> lines;
        try { lines = Files.readAllLines(file, StandardCharsets.UTF_8); }
        catch (NoSuchFileException ignored) { return List.of(); }
        if (lines.isEmpty() || !HEADER.equals(lines.getFirst())) throw new IOException("Невідомий формат файлу.");
        List<Contact> contacts = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        for (int i = 1; i < lines.size(); i++) {
            String[] fields = lines.get(i).split("\\t", -1);
            if (fields.length != 6) throw new IOException("Пошкоджений рядок " + (i + 1));
            try {
                UUID id = UUID.fromString(fields[0]);
                if (!seen.add(id)) throw new IllegalArgumentException("Дублікат ID");
                contacts.add(new Contact(id, decode(fields[1]), decode(fields[2]), decode(fields[3]),
                        decode(fields[4]), decode(fields[5])));
            } catch (IllegalArgumentException err) {
                throw new IOException("Пошкоджений рядок " + (i + 1), err);
            }
        }
        return List.copyOf(contacts);
    }

    void write(Collection<Contact> contacts) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Contact c : contacts) {
            lines.add(String.join("\t", c.id().toString(), encode(c.name()), encode(c.phone()),
                    encode(c.email()), encode(c.address()), encode(c.notes())));
        }
        Path parent = file.getParent();
        Files.createDirectories(parent);
        Path draft = Files.createTempFile(parent, "ledger-", ".tmp");
        try {
            Files.write(draft, lines, StandardCharsets.UTF_8);
            try { Files.move(draft, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ignored) {
                Files.move(draft, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(draft); }
    }

    private static String encode(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String text) {
        return new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8);
    }
}
