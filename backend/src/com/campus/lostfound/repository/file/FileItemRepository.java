package com.campus.lostfound.repository.file;

import com.campus.lostfound.model.Item;
import com.campus.lostfound.repository.ItemRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FileItemRepository implements ItemRepository {
    private final FileDataStore store;

    public FileItemRepository(FileDataStore store) {
        this.store = store;
    }

    @Override
    public List<Item> findAll() {
        return store.read(() -> new ArrayList<>(store.itemsMap().values()));
    }

    @Override
    public Optional<Item> findById(String id) {
        return store.read(() -> Optional.ofNullable(store.itemsMap().get(id)));
    }

    @Override
    public Item save(Item item) {
        return store.write(() -> {
            store.itemsMap().put(item.getId(), item);
            return item;
        });
    }

    @Override
    public boolean deleteById(String id) {
        return store.write(() -> store.itemsMap().remove(id) != null);
    }
}
