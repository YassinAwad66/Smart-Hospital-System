package data;

import java.util.List;

import model.Identifiable;

public interface Repository<T extends Identifiable> {

    void save(T item);

    T findById(String id);

    List<T> findAll();

    void delete(String id);
}