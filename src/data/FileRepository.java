package data;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.io.ObjectInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.Base64;
import java.util.function.Function;

import exceptions.HospitalException;
import model.*;

/**
 * Saves items of one type in a plain CSV file (a header row, then one row per item).
 * The repository only needs the file plus how an item becomes a row and back,
 * so any type can be stored with the public constructor; the factories below
 * are ready-made for the hospital entities.
 */
public class FileRepository<T extends Identifiable> implements Repository<T> {
    private final Path file;
    private final List<String> headers;
    private final Function<T, List<String>> toRow;
    private final Function<List<String>, T> fromRow;
    private List<T> items;

    public FileRepository(Path file, List<String> headers,
                          Function<T, List<String>> toRow, Function<List<String>, T> fromRow) {
        this.file = file;
        this.headers = headers;
        this.toRow = toRow;
        this.fromRow = fromRow;
        this.items = load();
    }

    // ---- Repository ----

    @Override
    public void save(T item) {
        List<T> copy = new ArrayList<>(items);
        int index = indexOf(item.getId());
        if (index == -1) copy.add(item);
        else copy.set(index, item);
        store(copy);
        items = copy;
    }

    @Override
    public T findById(String id) {
        int index = indexOf(id);
        return index == -1 ? null : items.get(index);
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(items);
    }

    @Override
    public void delete(String id) {
        int index = indexOf(id);
        if (index == -1) return;
        List<T> copy = new ArrayList<>(items);
        copy.remove(index);
        store(copy);
        items = copy;
    }

    private int indexOf(String id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(id)) return i;
        }
        return -1;
    }

    // ---- File reading and writing ----

    private List<T> load() {
        if (!Files.exists(file)) return new ArrayList<>();
        try {
            List<List<String>> rows = parse(Files.readString(file, StandardCharsets.UTF_8));
            if (rows.isEmpty()) return new ArrayList<>();
            if (rows.get(0).equals(List.of("id", "serializedObject"))) {
                List<T> migrated = readLegacy(rows);
                store(migrated);
                return migrated;
            }
            if (!rows.get(0).equals(headers)) throw new HospitalException("Invalid CSV header in " + file);
            List<T> result = new ArrayList<>();
            for (List<String> row : rows.subList(1, rows.size())) {
                if (row.size() != headers.size()) throw new HospitalException("Invalid CSV row in " + file);
                result.add(fromRow.apply(row));
            }
            return result;
        } catch (HospitalException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new HospitalException("Cannot read " + file, e);
        }
    }

    @SuppressWarnings("unchecked")
    private List<T> readLegacy(List<List<String>> rows) {
        List<T> result = new ArrayList<>();
        for (List<String> row : rows.subList(1, rows.size())) {
            if (row.size() != 2) throw new HospitalException("Invalid legacy CSV row in " + file);
            byte[] bytes = Base64.getDecoder().decode(row.get(1));
            try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
                result.add((T) in.readObject());
            } catch (IOException | ClassNotFoundException e) {
                throw new HospitalException("Cannot migrate " + file, e);
            }
        }
        return result;
    }

    private void store(List<T> list) {
        StringBuilder text = new StringBuilder(toLine(headers)).append('\n');
        for (T item : list) text.append(toLine(toRow.apply(item))).append('\n');
        Path temp = Path.of(file + ".tmp");
        try {
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new HospitalException("Cannot save " + file, e);
        }
    }

    // ---- CSV text ----

    private static String toLine(List<String> values) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) line.append(',');
            line.append(quote(values.get(i)));
        }
        return line.toString();
    }

    private static String quote(String value) {
        if (value == null) return "";
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        return needsQuotes ? '"' + value.replace("\"", "\"\"") + '"' : value;
    }

    /** Splits CSV text into rows of values; blank lines are skipped. */
    private static List<List<String>> parse(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c != '"') {
                    value.append(c);
                } else if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    value.append('"');
                    i++;
                } else {
                    quoted = false;
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(value.toString());
                value.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
                endRow(rows, row, value);
                row = new ArrayList<>();
            } else {
                value.append(c);
            }
        }
        if (quoted) throw new IllegalArgumentException("Unclosed quote in CSV");
        endRow(rows, row, value);
        return rows;
    }

    private static void endRow(List<List<String>> rows, List<String> row, StringBuilder value) {
        if (row.isEmpty() && value.length() == 0) return; // blank line
        row.add(value.toString());
        value.setLength(0);
        rows.add(row);
    }
}

