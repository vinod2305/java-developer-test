package com.developer.test.service;

import com.developer.test.dto.StatsResponse;
import com.developer.test.dto.UpdateTaskRequest;
import com.developer.test.model.Task;
import com.developer.test.model.User;
import com.developer.test.repository.TaskRepository;
import com.developer.test.repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Optional;

/**
 * Service layer for user and task data, backed by an H2 database via Spring Data JPA.
 *
 * <p>Read methods are cached with Caffeine (60-second TTL). All write methods carry
 * {@code @CacheEvict} so the cache stays consistent without waiting for TTL expiry.
 *
 * <p>Sample data is seeded on first startup via {@link #seedIfEmpty()}.
 */
@Service
public class DataStore {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    public DataStore(UserRepository userRepository, TaskRepository taskRepository) {
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
    }

    /** Seeds sample users and tasks only when the database tables are empty (first run). */
    @PostConstruct
    void seedIfEmpty() {
        if (userRepository.count() > 0) return;
        userRepository.save(new User(null, "John Doe", "john@example.com", "developer"));
        userRepository.save(new User(null, "Jane Smith", "jane@example.com", "designer"));
        userRepository.save(new User(null, "Bob Johnson", "bob@example.com", "manager"));
        taskRepository.save(new Task(null, "Implement authentication", "pending", 1));
        taskRepository.save(new Task(null, "Design user interface", "in-progress", 2));
        taskRepository.save(new Task(null, "Review code changes", "completed", 3));
    }

    // ── Users ────────────────────────────────────────────────────────────────

    @Cacheable(value = "users", key = "'all'")
    public List<User> getUsers() {
        return userRepository.findAll();
    }

    @Cacheable(value = "users", key = "#id")
    public User getUserById(int id) {
        return userRepository.findById(id).orElse(null);
    }

    /** Returns {@code true} if a user with the given ID exists. */
    public boolean userExists(int id) {
        return userRepository.existsById(id);
    }

    /**
     * Persists a new user (id must be {@code null} — assigned by the database).
     * Evicts the users cache so the next read reflects the new entry.
     */
    @Caching(evict = {
        @CacheEvict(value = "users", allEntries = true),
        @CacheEvict(value = "stats", allEntries = true)
    })
    public User addUser(User user) {
        return userRepository.save(user);
    }

    // ── Tasks ────────────────────────────────────────────────────────────────

    /**
     * Returns tasks filtered by optional status and/or userId.
     * Dispatches to the appropriate Spring Data query method rather than
     * filtering in-memory, so the database does the work.
     */
    @Cacheable(value = "tasks", key = "#status + ':' + #userId")
    public List<Task> getTasks(String status, String userId) {
        boolean hasStatus = status != null && !status.isEmpty();
        boolean hasUserId = userId != null && !userId.isEmpty();
        if (hasStatus && hasUserId) {
            return taskRepository.findByStatusAndUserId(status, Integer.parseInt(userId));
        }
        if (hasStatus) return taskRepository.findByStatus(status);
        if (hasUserId) return taskRepository.findByUserId(Integer.parseInt(userId));
        return taskRepository.findAll();
    }

    /**
     * Persists a new task (id must be {@code null} — assigned by the database).
     * Evicts the tasks and stats caches.
     */
    @Caching(evict = {
        @CacheEvict(value = "tasks", allEntries = true),
        @CacheEvict(value = "stats", allEntries = true)
    })
    public Task addTask(Task task) {
        return taskRepository.save(task);
    }

    /**
     * Partially updates the task — only non-null fields in {@code req} are applied.
     *
     * @return the saved task, or {@code null} if no task with {@code id} exists
     */
    @Caching(evict = {
        @CacheEvict(value = "tasks", allEntries = true),
        @CacheEvict(value = "stats", allEntries = true)
    })
    public Task updateTask(int id, UpdateTaskRequest req) {
        Optional<Task> found = taskRepository.findById(id);
        if (!found.isPresent()) return null;
        Task task = found.get();
        if (req.getTitle() != null) task.setTitle(req.getTitle());
        if (req.getStatus() != null) task.setStatus(req.getStatus());
        if (req.getUserId() != null) task.setUserId(req.getUserId());
        return taskRepository.save(task);
    }

    // ── Stats ─────────────────────────────────────────────────────────────────

    /** Computes aggregate statistics using database-level counts where possible. */
    @Cacheable("stats")
    public StatsResponse getStats() {
        StatsResponse stats = new StatsResponse();
        stats.getUsers().setTotal((int) userRepository.count());
        stats.getTasks().setTotal((int) taskRepository.count());
        stats.getTasks().setPending((int) taskRepository.countByStatus("pending"));
        stats.getTasks().setInProgress((int) taskRepository.countByStatus("in-progress"));
        stats.getTasks().setCompleted((int) taskRepository.countByStatus("completed"));
        return stats;
    }
}
