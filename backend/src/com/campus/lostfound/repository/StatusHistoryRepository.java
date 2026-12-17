package com.campus.lostfound.repository;

import com.campus.lostfound.model.StatusHistory;
import java.util.List;

public interface StatusHistoryRepository {
    List<StatusHistory> findByItemId(String itemId);
    StatusHistory save(StatusHistory entry);
    boolean deleteByItemId(String itemId);
}
