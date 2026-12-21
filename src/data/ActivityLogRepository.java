package data;

import java.util.List;
import java.util.function.Supplier;
import java.util.function.Consumer;
import model.*;
import exceptions.HospitalException;

// Decorator: adds activity logging to an existing repository.
public class ActivityLogRepository<T extends Identifiable> implements Repository<T> {
    private final Repository<T> repository;
    private final Consumer<ActivityEntry> logs;
    private final Supplier<User> session;
    private final Supplier<String> idSupplier;
    private final String type;

    public ActivityLogRepository(Repository<T> repository, Consumer<ActivityEntry> logs,
                                 Supplier<User> session, Supplier<String> idSupplier, String type) {
        this.repository = repository;
        this.logs = logs;
        this.session = session;
        this.idSupplier = idSupplier;
        this.type = type;
    }
    @Override public void save(T item) {
        boolean exists = repository.findById(item.getId()) != null;
        repository.save(item);
        record((exists ? "Updated " : "Added ") + type + " " + item.getId());
    }
    @Override public void delete(String id) {
        if (repository.findById(id) == null) return;
        repository.delete(id);
        record("Deleted " + type + " " + id);
    }
    @Override public T findById(String id) { return repository.findById(id); }
    @Override public List<T> findAll() { return repository.findAll(); }

    private void record(String text) {
        User user = session.get();
        try {
            logs.accept(new ActivityEntry(idSupplier.get(),
                    user == null ? "System" : user.getUsername(), text));
        } catch (HospitalException e) {
            // The original operation already succeeded. Do not report it as failed.
            System.err.println("Activity log could not be saved: " + e.getMessage());
        }
    }
}
