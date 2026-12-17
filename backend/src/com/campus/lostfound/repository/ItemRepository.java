package com.campus.lostfound.repository;

import com.campus.lostfound.model.Item;
import java.util.List;
import java.util.Optional;

public interface ItemRepository {
    List<Item> findAll();
    Optional<Item> findById(String id);
    Item save(Item item);
    boolean deleteById(String id);
}
