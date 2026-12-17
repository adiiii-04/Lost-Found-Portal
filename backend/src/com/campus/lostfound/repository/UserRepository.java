package com.campus.lostfound.repository;

import com.campus.lostfound.model.User;
import java.util.List;
import java.util.Optional;

public interface UserRepository {
    List<User> findAll();
    Optional<User> findById(String id);
    Optional<User> findByEmail(String collegeEmail);
    User save(User user);
}
