package com.campus.lostfound.repository.file;

import com.campus.lostfound.model.Claim;
import com.campus.lostfound.repository.ClaimRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FileClaimRepository implements ClaimRepository {
    private final FileDataStore store;

    public FileClaimRepository(FileDataStore store) {
        this.store = store;
    }

    @Override
    public List<Claim> findAll() {
        return store.read(() -> new ArrayList<>(store.claimsMap().values()));
    }

    @Override
    public Optional<Claim> findById(String id) {
        return store.read(() -> Optional.ofNullable(store.claimsMap().get(id)));
    }

    @Override
    public List<Claim> findByItemId(String itemId) {
        return store.read(() -> store.claimsMap().values().stream()
            .filter(c -> itemId != null && itemId.equals(c.getItemId()))
            .toList());
    }

    @Override
    public List<Claim> findByClaimantId(String claimantId) {
        return store.read(() -> store.claimsMap().values().stream()
            .filter(c -> claimantId != null && claimantId.equals(c.getClaimantId()))
            .toList());
    }

    @Override
    public Claim save(Claim claim) {
        return store.write(() -> {
            store.claimsMap().put(claim.getId(), claim);
            return claim;
        });
    }

    @Override
    public boolean deleteByItemId(String itemId) {
        return store.write(() -> store.claimsMap().values().removeIf(c -> itemId.equals(c.getItemId())));
    }
}
