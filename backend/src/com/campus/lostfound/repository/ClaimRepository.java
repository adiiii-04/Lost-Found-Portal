package com.campus.lostfound.repository;

import com.campus.lostfound.model.Claim;
import java.util.List;
import java.util.Optional;

public interface ClaimRepository {
    List<Claim> findAll();
    Optional<Claim> findById(String id);
    List<Claim> findByItemId(String itemId);
    List<Claim> findByClaimantId(String claimantId);
    Claim save(Claim claim);
    boolean deleteByItemId(String itemId);
}
