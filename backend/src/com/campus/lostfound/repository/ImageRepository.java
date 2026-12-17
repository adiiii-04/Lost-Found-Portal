package com.campus.lostfound.repository;

import com.campus.lostfound.model.ItemImage;
import java.util.List;
import java.util.Optional;

public interface ImageRepository {
    List<ItemImage> findAll();
    Optional<ItemImage> findById(String id);
    Optional<ItemImage> findByItemId(String itemId);
    ItemImage save(ItemImage image);
    boolean deleteByItemId(String itemId);
}
