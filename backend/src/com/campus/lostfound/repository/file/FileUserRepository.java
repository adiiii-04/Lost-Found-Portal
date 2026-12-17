package com.campus.lostfound.repository.file;

import com.campus.lostfound.model.User;
import com.campus.lostfound.repository.UserRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FileUserRepository implements UserRepository {
    private final FileDataStore store;

    public FileUserRepository(FileDataStore store) {
        this.store = store;
    }

    @Override
    public List<User> findAll() {
        return store.read(() -> new ArrayList<>(store.usersMap().values()));
    }

    @Override
    public Optional<User> findById(String id) {
        return store.read(() -> Optional.ofNullable(store.usersMap().get(id)));
    }

    @Override
    public Optional<User> findByEmail(String collegeEmail) {
        if (collegeEmail == null) return Optional.empty();
        String target = collegeEmail.trim().toLowerCase();
        return store.read(() -> store.usersMap().values().stream()
            .filter(u -> u.getCollegeEmail() != null && u.getCollegeEmail().trim().toLowerCase().equals(target))
            .findFirst());
    }

    @Override
    public User save(User user) {
        return store.write(() -> {
            store.usersMap().put(user.getId(), user);
            return user;
        });
    }
}
