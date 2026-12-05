package data;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import exceptions.HospitalException;
import model.Identifiable;

public class FileRepository<T extends Identifiable> implements Repository<T> {
    private final Path file;
    private List<T> items;

    public FileRepository(Path file) {
        this.file = file;
        this.items = readFile();
    }

    @Override
    public void save(T item) {
        List<T> copy = new ArrayList<>(items);
        int index = indexOf(item.getId());
        if (index == -1) {
            copy.add(item);          // new object
        } else {
            copy.set(index, item);   // existing object: replace it
        }
        writeFile(copy);
        items = copy;                // reached only if writing succeeded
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
        if (index == -1) {
            return;                  // nothing to delete
        }
        List<T> copy = new ArrayList<>(items);
        copy.remove(index);
        writeFile(copy);
        items = copy;
    }

    private int indexOf(String id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    @SuppressWarnings("unchecked")
    private List<T> readFile() {
        if (!Files.exists(file)) {
            return new ArrayList<>();    // first run
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            return (List<T>) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new HospitalException("Cannot read " + file, e);
        }
    }

    private void writeFile(List<T> list) {
        Path temp = Path.of(file + ".tmp");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temp))) {
                out.writeObject(list);
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new HospitalException("Cannot save " + file, e);
        }
    }
}