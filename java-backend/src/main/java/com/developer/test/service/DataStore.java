package com.developer.test.service;

import com.developer.test.dto.UpdateTaskRequest;
import com.developer.test.model.Task;
import com.developer.test.model.User;
import com.developer.test.dto.StatsResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * In-memory data store for users and tasks.
 *
 * <p>Uses {@link ConcurrentHashMap} for thread-safe reads and writes without
 * locking the entire map, and {@link AtomicInteger} for lock-free monotonic ID
 * generation. Both are safe for concurrent Spring MVC request threads.
 *
 * <p>Data is lost on application restart — this is intentional for the test
 * environment. Replace with a JPA repository for persistence.
 */
@Service
public class DataStore {

    private final ConcurrentHashMap<Integer, User> users = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Task> tasks = new ConcurrentHashMap<>();
    private final AtomicInteger nextUserId = new AtomicInteger(1);
    private final AtomicInteger nextTaskId = new AtomicInteger(1);

    public DataStore() {
        // Seed with representative data so the UI is non-empty on first load
        users.put(1, new User(1, "John Doe", "john@example.com", "developer"));
        users.put(2, new User(2, "Jane Smith", "jane@example.com", "designer"));
        users.put(3, new User(3, "Bob Johnson", "bob@example.com", "manager"));

        tasks.put(1, new Task(1, "Implement authentication", "pending", 1));
        tasks.put(2, new Task(2, "Design user interface", "in-progress", 2));
        tasks.put(3, new Task(3, "Review code changes", "completed", 3));

        nextUserId.set(4);
        nextTaskId.set(4);
    }

    /** Returns a snapshot of all users. Order is not guaranteed (map iteration). */
    public List<User> getUsers() {
        return new ArrayList<>(users.values());
    }

    /** Returns the user with the given ID, or {@code null} if not found. */
    public User getUserById(int id) {
        return users.get(id);
    }

    /**
     * Assigns a unique ID to the user, persists it, and returns it.
     * The caller should pass a user with id=0; the id field is overwritten here.
     */
    public User addUser(User user) {
        int id = nextUserId.getAndIncrement();
        user.setId(id);
        users.put(id, user);
        return user;
    }

    /** Returns {@code true} if a user with the given ID exists. */
    public boolean userExists(int id) {
        return users.containsKey(id);
    }

    /**
     * Assigns a unique ID to the task, persists it, and returns it.
     * The caller should pass a task with id=0; the id field is overwritten here.
     */
    public Task addTask(Task task) {
        int id = nextTaskId.getAndIncrement();
        task.setId(id);
        tasks.put(id, task);
        return task;
    }

    /**
     * Partially updates the task identified by {@code id}.
     *
     * <p>Only non-null fields in {@code req} are applied — a null field means
     * "leave this field unchanged". This mirrors standard PATCH semantics even
     * though the endpoint is a PUT (full-replacement PUT would require all fields).
     *
     * @return the updated task, or {@code null} if no task with {@code id} exists
     */
    public Task updateTask(int id, UpdateTaskRequest req) {
        Task task = tasks.get(id);
        if (task == null) {
            return null;
        }
        if (req.getTitle() != null) {
            task.setTitle(req.getTitle());
        }
        if (req.getStatus() != null) {
            task.setStatus(req.getStatus());
        }
        if (req.getUserId() != null) {
            task.setUserId(req.getUserId());
        }
        return task;
    }

    /**
     * Returns tasks filtered by optional {@code status} and/or {@code userId}.
     * A null or empty string for either parameter means "no filter on that field".
     */
    public List<Task> getTasks(String status, String userId) {
        List<Task> allTasks = new ArrayList<>(tasks.values());

        return allTasks.stream()
                .filter(task -> {
                    boolean matchStatus = status == null || status.isEmpty() || task.getStatus().equals(status);
                    boolean matchUserId = userId == null || userId.isEmpty() ||
                            task.getUserId() == Integer.parseInt(userId);
                    return matchStatus && matchUserId;
                })
                .collect(Collectors.toList());
    }

    /** Computes and returns a live snapshot of user and task statistics. */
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
}
