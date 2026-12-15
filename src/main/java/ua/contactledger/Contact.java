package ua.contactledger;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

record Contact(UUID id, String name, String phone, String email, String address, String notes) {
    Contact {
        Objects.requireNonNull(id);
        name = trim(name);
        phone = trim(phone);
        email = trim(email);
        address = trim(address);
        notes = trim(notes);
        if (name.isEmpty()) throw new IllegalArgumentException("Ім’я не може бути порожнім.");
    }

    boolean matches(String query) {
        String q = trim(query).toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;
        if (name.toLowerCase(Locale.ROOT).contains(q) || email.toLowerCase(Locale.ROOT).contains(q)
                || phone.toLowerCase(Locale.ROOT).contains(q)) return true;
        if (!q.matches("[+0-9(). -]+")) return false;
        String digits = q.replaceAll("[^0-9]", "");
        return !digits.isEmpty() && phone.replaceAll("[^0-9]", "").contains(digits);
    }

    private static String trim(String value) { return value == null ? "" : value.strip(); }
}
