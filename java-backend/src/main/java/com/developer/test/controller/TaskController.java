package com.developer.test.controller;

import com.developer.test.dto.CreateTaskRequest;
import com.developer.test.dto.ErrorResponse;
import com.developer.test.dto.TasksResponse;
import com.developer.test.dto.UpdateTaskRequest;
import com.developer.test.model.Task;
import com.developer.test.service.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * REST controller for task management.
 *
 * <p>Accepted status values are enforced against {@link #VALID_STATUSES} rather than
 * an enum so the constraint is visible in one place and the error message can list
 * all valid options explicitly.
 */
@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "*")
public class TaskController {

    private static final Set<String> VALID_STATUSES =
            new HashSet<>(Arrays.asList("pending", "in-progress", "completed"));

    private final DataStore dataStore;

    public TaskController(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * GET /api/tasks
     *
     * @param status optional filter — must match exactly (e.g. {@code "pending"})
     * @param userId optional filter — tasks belonging to this user ID
     * @return matching tasks wrapped in a {@link TasksResponse} with a count field
     */
    @GetMapping
    public ResponseEntity<TasksResponse> getTasks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String userId) {
        List<Task> tasks = dataStore.getTasks(status, userId);
        return ResponseEntity.ok(new TasksResponse(tasks, tasks.size()));
    }

    /**
     * POST /api/tasks — creates a new task.
     *
     * <p>Required fields: {@code title}, {@code status} (one of: pending, in-progress,
     * completed), {@code userId} (must reference an existing user). Returns 201 with
     * the created task, or 400 with an {@link ErrorResponse} on validation failure.
     */
    @PostMapping
    public ResponseEntity<?> createTask(@RequestBody CreateTaskRequest req) {
        if (isBlank(req.getTitle())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Title is required"));
        }
        if (isBlank(req.getStatus())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Status is required"));
        }
        if (!VALID_STATUSES.contains(req.getStatus())) {
            return ResponseEntity.badRequest().body(
                    new ErrorResponse("Status must be one of: pending, in-progress, completed"));
        }
        if (req.getUserId() == null) {
            return ResponseEntity.badRequest().body(new ErrorResponse("UserId is required"));
        }
        if (!dataStore.userExists(req.getUserId())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("User not found"));
        }

        Task task = new Task(0, req.getTitle().trim(), req.getStatus(), req.getUserId());
        Task created = dataStore.addTask(task);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * PUT /api/tasks/{id} — partially updates an existing task.
     *
     * <p>Only fields present in the request body are updated; omitted fields retain
     * their current values. Validates {@code status} and {@code userId} if provided.
     *
     * @return 200 with the updated task, 404 if the task does not exist,
     *         or 400 on validation failure
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateTask(@PathVariable int id, @RequestBody UpdateTaskRequest req) {
        if (req.getStatus() != null && !VALID_STATUSES.contains(req.getStatus())) {
            return ResponseEntity.badRequest().body(
                    new ErrorResponse("Status must be one of: pending, in-progress, completed"));
        }
        if (req.getUserId() != null && !dataStore.userExists(req.getUserId())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("User not found"));
        }

        Task updated = dataStore.updateTask(id, req);
        if (updated == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("Task not found"));
        }
        return ResponseEntity.ok(updated);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
