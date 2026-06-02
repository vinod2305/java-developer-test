package com.developer.test.service;

import com.developer.test.dto.StatsResponse;
import com.developer.test.dto.UpdateTaskRequest;
import com.developer.test.model.Task;
import com.developer.test.model.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataStoreTest {

    private DataStore dataStore;

    @BeforeEach
    void setUp() {
        // Empty dataFilePath disables file I/O so tests are fully in-memory and isolated
        dataStore = new DataStore("", new ObjectMapper());
    }

    // ── addUser ──────────────────────────────────────────────────────────────

    @Test
    void addUser_assignsNextAvailableId() {
        User user = dataStore.addUser(new User(0, "Alice", "alice@test.com", "developer"));
        assertEquals(4, user.getId());
    }

    @Test
    void addUser_secondUserGetsIncrementedId() {
        dataStore.addUser(new User(0, "Alice", "a@a.com", "dev"));
        User second = dataStore.addUser(new User(0, "Bob", "b@b.com", "dev"));
        assertEquals(5, second.getId());
    }

    @Test
    void addUser_appearsInGetUsers() {
        dataStore.addUser(new User(0, "Alice", "alice@test.com", "developer"));
        List<User> users = dataStore.getUsers();
        assertEquals(4, users.size());
        assertTrue(users.stream().anyMatch(u -> u.getName().equals("Alice")));
    }

    // ── userExists ───────────────────────────────────────────────────────────

    @Test
    void userExists_trueForAllSeededUsers() {
        assertTrue(dataStore.userExists(1));
        assertTrue(dataStore.userExists(2));
        assertTrue(dataStore.userExists(3));
    }

    @Test
    void userExists_falseForNonExistentUser() {
        assertFalse(dataStore.userExists(999));
    }

    @Test
    void userExists_trueAfterAddingUser() {
        User u = dataStore.addUser(new User(0, "Alice", "a@a.com", "dev"));
        assertTrue(dataStore.userExists(u.getId()));
    }

    // ── addTask ───────────────────────────────────────────────────────────────

    @Test
    void addTask_assignsNextAvailableId() {
        Task task = dataStore.addTask(new Task(0, "New task", "pending", 1));
        assertEquals(4, task.getId());
    }

    @Test
    void addTask_appearsInGetTasks() {
        dataStore.addTask(new Task(0, "New task", "pending", 1));
        assertEquals(4, dataStore.getTasks(null, null).size());
    }

    // ── updateTask ───────────────────────────────────────────────────────────

    @Test
    void updateTask_returnsNullForNonExistentId() {
        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setStatus("completed");
        assertNull(dataStore.updateTask(999, req));
    }

    @Test
    void updateTask_updatesStatusOnly() {
        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setStatus("completed");
        Task updated = dataStore.updateTask(1, req);
        assertNotNull(updated);
        assertEquals("completed", updated.getStatus());
        assertEquals("Implement authentication", updated.getTitle()); // unchanged
        assertEquals(1, updated.getUserId());                         // unchanged
    }

    @Test
    void updateTask_updatesTitleOnly() {
        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setTitle("Refactored title");
        Task updated = dataStore.updateTask(1, req);
        assertEquals("Refactored title", updated.getTitle());
        assertEquals("pending", updated.getStatus()); // unchanged
    }

    @Test
    void updateTask_updatesAllFields() {
        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setTitle("New title");
        req.setStatus("completed");
        req.setUserId(2);
        Task updated = dataStore.updateTask(1, req);
        assertEquals("New title", updated.getTitle());
        assertEquals("completed", updated.getStatus());
        assertEquals(2, updated.getUserId());
    }

    @Test
    void updateTask_emptyRequest_changesNothing() {
        Task updated = dataStore.updateTask(1, new UpdateTaskRequest());
        assertEquals("Implement authentication", updated.getTitle());
        assertEquals("pending", updated.getStatus());
        assertEquals(1, updated.getUserId());
    }

    // ── getTasks filters ─────────────────────────────────────────────────────

    @Test
    void getTasks_noFilter_returnsAll() {
        assertEquals(3, dataStore.getTasks(null, null).size());
    }

    @Test
    void getTasks_filterByStatus_pending() {
        List<Task> result = dataStore.getTasks("pending", null);
        assertEquals(1, result.size());
        assertTrue(result.stream().allMatch(t -> t.getStatus().equals("pending")));
    }

    @Test
    void getTasks_filterByStatus_inProgress() {
        List<Task> result = dataStore.getTasks("in-progress", null);
        assertEquals(1, result.size());
        assertEquals("in-progress", result.get(0).getStatus());
    }

    @Test
    void getTasks_filterByStatus_completed() {
        List<Task> result = dataStore.getTasks("completed", null);
        assertEquals(1, result.size());
        assertEquals("completed", result.get(0).getStatus());
    }

    @Test
    void getTasks_filterByUserId() {
        List<Task> result = dataStore.getTasks(null, "1");
        assertFalse(result.isEmpty());
        assertTrue(result.stream().allMatch(t -> t.getUserId() == 1));
    }

    @Test
    void getTasks_filterByStatusAndUserId() {
        List<Task> result = dataStore.getTasks("pending", "1");
        assertEquals(1, result.size());
        assertEquals("pending", result.get(0).getStatus());
        assertEquals(1, result.get(0).getUserId());
    }

    @Test
    void getTasks_filterByUnknownStatus_returnsEmpty() {
        List<Task> result = dataStore.getTasks("unknown", null);
        assertTrue(result.isEmpty());
    }

    // ── getStats ─────────────────────────────────────────────────────────────

    @Test
    void getStats_reflectsSeededData() {
        StatsResponse stats = dataStore.getStats();
        assertEquals(3, stats.getUsers().getTotal());
        assertEquals(3, stats.getTasks().getTotal());
        assertEquals(1, stats.getTasks().getPending());
        assertEquals(1, stats.getTasks().getInProgress());
        assertEquals(1, stats.getTasks().getCompleted());
    }

    @Test
    void getStats_updatesAfterAddingUser() {
        dataStore.addUser(new User(0, "Alice", "a@a.com", "dev"));
        assertEquals(4, dataStore.getStats().getUsers().getTotal());
    }

    @Test
    void getStats_updatesAfterAddingTask() {
        dataStore.addTask(new Task(0, "Extra", "pending", 1));
        StatsResponse stats = dataStore.getStats();
        assertEquals(4, stats.getTasks().getTotal());
        assertEquals(2, stats.getTasks().getPending());
    }
}
