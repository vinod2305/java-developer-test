package com.developer.test.service;

import com.developer.test.dto.StatsResponse;
import com.developer.test.dto.UpdateTaskRequest;
import com.developer.test.model.Task;
import com.developer.test.model.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * In-memory data store for users and tasks, backed by a JSON file for persistence.
 *
 * <p>Uses {@link ConcurrentHashMap} for thread-safe reads/writes and
 * {@link AtomicInteger} for lock-free ID generation. On every write the store
 * is serialised to {@code datastore.file} (configurable via application.properties)
 * so data survives application restarts.
 *
 * <p>Read methods are annotated with {@code @Cacheable} (Caffeine, 60-second TTL);
 * all write methods carry {@code @CacheEvict} to keep the cache consistent.
 */
@Service
public class DataStore {

    private static final Logger log = LoggerFactory.getLogger(DataStore.class);

    private final ConcurrentHashMap<Integer, User> users = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Task> tasks = new ConcurrentHashMap<>();
    private final AtomicInteger nextUserId = new AtomicInteger(1);
    private final AtomicInteger nextTaskId = new AtomicInteger(1);

    private final String dataFilePath;
    private final ObjectMapper objectMapper;

    /**
     * Production constructor — Spring injects the file path from application.properties.
     * Loads persisted data on startup, then seeds sample data if the store is empty.
     */
    @Autowired
    public DataStore(@Value("${datastore.file:./data/datastore.json}") String dataFilePath) {
        this(dataFilePath, new ObjectMapper());
    }

    /**
     * Package-private constructor used by unit tests to disable file I/O
     * (pass an empty string for {@code dataFilePath}).
     */
    DataStore(String dataFilePath, ObjectMapper objectMapper) {
        this.dataFilePath = dataFilePath;
        this.objectMapper = objectMapper;
        loadFromFile();
        seedIfEmpty();
    }

    // ── Reads (cached) ───────────────────────────────────────────────────────

    /** Returns a snapshot of all users. Cache key: {@code "all"}. */
    @Cacheable(value = "users", key = "'all'")
    public List<User> getUsers() {
        return new ArrayList<>(users.values());
    }

    /** Returns the user with the given ID, or {@code null} if not found. */
    @Cacheable(value = "users", key = "#id")
    public User getUserById(int id) {
        return users.get(id);
    }

    /** Returns {@code true} if a user with the given ID exists. */
    public boolean userExists(int id) {
        return users.containsKey(id);
    }

    /**
     * Returns tasks filtered by optional status and/or userId.
     * Null or empty string means "no filter on that field".
     */
    @Cacheable(value = "tasks", key = "#status + ':' + #userId")
    public List<Task> getTasks(String status, String userId) {
        return new ArrayList<>(tasks.values()).stream()
                .filter(task -> {
                    boolean matchStatus = status == null || status.isEmpty()
                            || task.getStatus().equals(status);
                    boolean matchUserId = userId == null || userId.isEmpty()
                            || task.getUserId() == Integer.parseInt(userId);
                    return matchStatus && matchUserId;
                })
                .collect(Collectors.toList());
    }

    /** Computes a live snapshot of user and task statistics. */
    @Cacheable("stats")
    public StatsResponse getStats() {
        StatsResponse stats = new StatsResponse();
        stats.getUsers().setTotal(users.size());
        stats.getTasks().setTotal(tasks.size());
        for (Task task : tasks.values()) {
            switch (task.getStatus()) {
                case "pending":
                    stats.getTasks().setPending(stats.getTasks().getPending() + 1);
                    break;
                case "in-progress":
                    stats.getTasks().setInProgress(stats.getTasks().getInProgress() + 1);
                    break;
                case "completed":
                    stats.getTasks().setCompleted(stats.getTasks().getCompleted() + 1);
                    break;
            }
        }
        return stats;
    }

    // ── Writes (evict all caches on change) ──────────────────────────────────

    /**
     * Assigns a unique ID, persists the user, evicts caches, and returns the created user.
     * Pass a user with id=0; the id field is overwritten here.
     */
    @Caching(evict = {
        @CacheEvict(value = "users", allEntries = true),
        @CacheEvict(value = "stats", allEntries = true)
    })
    public User addUser(User user) {
        int id = nextUserId.getAndIncrement();
        user.setId(id);
        users.put(id, user);
        saveToFile();
        return user;
    }

    /**
     * Assigns a unique ID, persists the task, evicts caches, and returns the created task.
     * Pass a task with id=0; the id field is overwritten here.
     */
    @Caching(evict = {
        @CacheEvict(value = "tasks", allEntries = true),
        @CacheEvict(value = "stats", allEntries = true)
    })
    public Task addTask(Task task) {
        int id = nextTaskId.getAndIncrement();
        task.setId(id);
        tasks.put(id, task);
        saveToFile();
        return task;
    }

    /**
     * Partially updates the task — only non-null fields in {@code req} are applied.
     *
     * @return the updated task, or {@code null} if no task with {@code id} exists
     */
    @Caching(evict = {
        @CacheEvict(value = "tasks", allEntries = true),
        @CacheEvict(value = "stats", allEntries = true)
    })
    public Task updateTask(int id, UpdateTaskRequest req) {
        Task task = tasks.get(id);
        if (task == null) {
            return null;
        }
        if (req.getTitle() != null) task.setTitle(req.getTitle());
        if (req.getStatus() != null) task.setStatus(req.getStatus());
        if (req.getUserId() != null) task.setUserId(req.getUserId());
        saveToFile();
        return task;
    }

    // ── Persistence ──────────────────────────────────────────────────────────

    private void loadFromFile() {
        if (dataFilePath == null || dataFilePath.isEmpty()) return;
        File file = new File(dataFilePath);
        if (!file.exists()) return;
        try {
            PersistentState state = objectMapper.readValue(file, PersistentState.class);
            state.users.forEach(u -> users.put(u.getId(), u));
            state.tasks.forEach(t -> tasks.put(t.getId(), t));
            nextUserId.set(state.nextUserId);
            nextTaskId.set(state.nextTaskId);
            log.info("Loaded {} users and {} tasks from {}", state.users.size(), state.tasks.size(), dataFilePath);
        } catch (IOException e) {
            log.warn("Could not load data from {}: {}", dataFilePath, e.getMessage());
        }
    }

    private void saveToFile() {
        if (dataFilePath == null || dataFilePath.isEmpty()) return;
        try {
            File file = new File(dataFilePath);
            file.getParentFile().mkdirs();
            PersistentState state = new PersistentState();
            state.users = new ArrayList<>(users.values());
            state.tasks = new ArrayList<>(tasks.values());
            state.nextUserId = nextUserId.get();
            state.nextTaskId = nextTaskId.get();
            objectMapper.writeValue(file, state);
        } catch (IOException e) {
            log.error("Could not save data to {}: {}", dataFilePath, e.getMessage());
        }
    }

    private void seedIfEmpty() {
        if (!users.isEmpty()) return; // already loaded from file — don't overwrite
        users.put(1, new User(1, "John Doe", "john@example.com", "developer"));
        users.put(2, new User(2, "Jane Smith", "jane@example.com", "designer"));
        users.put(3, new User(3, "Bob Johnson", "bob@example.com", "manager"));
        tasks.put(1, new Task(1, "Implement authentication", "pending", 1));
        tasks.put(2, new Task(2, "Design user interface", "in-progress", 2));
        tasks.put(3, new Task(3, "Review code changes", "completed", 3));
        nextUserId.set(4);
        nextTaskId.set(4);
    }

    // ── Serialisation container ───────────────────────────────────────────────

    static class PersistentState {
        public List<User> users = new ArrayList<>();
        public List<Task> tasks = new ArrayList<>();
        public int nextUserId;
        public int nextTaskId;
    }
}
