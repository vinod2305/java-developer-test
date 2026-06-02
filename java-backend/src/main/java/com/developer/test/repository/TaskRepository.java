package com.developer.test.repository;

import com.developer.test.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link Task} entities.
 *
 * <p>Method names follow Spring Data naming conventions so the framework
 * generates the SQL automatically — no {@code @Query} annotations needed.
 */
public interface TaskRepository extends JpaRepository<Task, Integer> {

    List<Task> findByStatus(String status);

    List<Task> findByUserId(int userId);

    List<Task> findByStatusAndUserId(String status, int userId);

    long countByStatus(String status);
}
