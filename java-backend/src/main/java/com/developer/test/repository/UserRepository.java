package com.developer.test.repository;

import com.developer.test.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link User} entities.
 * Standard CRUD operations (findAll, findById, save, existsById, count)
 * are inherited from {@link JpaRepository} — no custom queries needed.
 */
public interface UserRepository extends JpaRepository<User, Integer> {
}
