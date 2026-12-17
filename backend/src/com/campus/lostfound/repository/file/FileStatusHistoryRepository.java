package com.campus.lostfound.repository.file;

import com.campus.lostfound.model.StatusHistory;
import com.campus.lostfound.repository.StatusHistoryRepository;

import java.util.List;

public class FileStatusHistoryRepository implements StatusHistoryRepository {
    private final FileDataStore store;

    public FileStatusHistoryRepository(FileDataStore store) {
        this.store = store;
    }

    @Override
    public List<StatusHistory> findByItemId(String itemId) {
        return store.read(() -> store.historyList().stream()
            .filter(h -> itemId != null && itemId.equals(h.getItemId()))
            .toList());
    }

    @Override
    public StatusHistory save(StatusHistory entry) {
        return store.write(() -> {
            store.historyList().add(entry);
            return entry;
        });
    }

    @Override
    public boolean deleteByItemId(String itemId) {
        return store.write(() -> store.historyList().removeIf(h -> itemId.equals(h.getItemId())));
    }
}
