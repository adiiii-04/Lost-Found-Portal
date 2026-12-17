package com.campus.lostfound.repository.file;

import com.campus.lostfound.model.ItemImage;
import com.campus.lostfound.repository.ImageRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FileImageRepository implements ImageRepository {
    private final FileDataStore store;

    public FileImageRepository(FileDataStore store) {
        this.store = store;
    }

    @Override
    public List<ItemImage> findAll() {
        return store.read(() -> new ArrayList<>(store.imagesMap().values()));
    }

    @Override
    public Optional<ItemImage> findById(String id) {
        return store.read(() -> Optional.ofNullable(store.imagesMap().get(id)));
    }

    @Override
    public Optional<ItemImage> findByItemId(String itemId) {
        return store.read(() -> store.imagesMap().values().stream()
            .filter(img -> itemId != null && itemId.equals(img.getItemId()))
            .findFirst());
    }

    @Override
    public ItemImage save(ItemImage image) {
        return store.write(() -> {
            store.imagesMap().put(image.getId(), image);
            return image;
        });
    }

    @Override
    public boolean deleteByItemId(String itemId) {
        return store.write(() -> store.imagesMap().values().removeIf(img -> itemId.equals(img.getItemId())));
    }
}
