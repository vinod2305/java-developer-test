package com.developer.test.service;

import com.developer.test.dto.StatsResponse;
import com.developer.test.dto.UpdateTaskRequest;
import com.developer.test.model.Task;
import com.developer.test.model.User;
import com.developer.test.repository.TaskRepository;
import com.developer.test.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link DataStore} with mocked JPA repositories.
 * Tests focus on the service-layer logic (dispatch, partial-update semantics,
 * stats aggregation) rather than database behaviour.
 */
@ExtendWith(MockitoExtension.class)
class DataStoreTest {

    @Mock UserRepository userRepository;
    @Mock TaskRepository taskRepository;
    @InjectMocks DataStore dataStore;
    // Note: @PostConstruct (seedIfEmpty) is NOT called by Mockito — that's intentional.

    // ── getUsers ──────────────────────────────────────────────────────────────

    @Test
    void getUsers_delegatesToRepository() {
        List<User> expected = List.of(new User(1, "Alice", "a@a.com", "dev"));
        when(userRepository.findAll()).thenReturn(expected);
        assertEquals(expected, dataStore.getUsers());
        verify(userRepository).findAll();
    }

    // ── getUserById ───────────────────────────────────────────────────────────

    @Test
    void getUserById_found_returnsUser() {
        User user = new User(1, "Alice", "a@a.com", "dev");
        when(userRepository.findById(1)).thenReturn(Optional.of(user));
        assertEquals(user, dataStore.getUserById(1));
    }

    @Test
    void getUserById_notFound_returnsNull() {
        when(userRepository.findById(999)).thenReturn(Optional.empty());
        assertNull(dataStore.getUserById(999));
    }

    // ── userExists ────────────────────────────────────────────────────────────

    @Test
    void userExists_delegatesToExistsById() {
        when(userRepository.existsById(1)).thenReturn(true);
        when(userRepository.existsById(999)).thenReturn(false);
        assertTrue(dataStore.userExists(1));
        assertFalse(dataStore.userExists(999));
    }

    // ── addUser ───────────────────────────────────────────────────────────────

    @Test
    void addUser_callsSaveAndReturnsSavedEntity() {
        User input = new User(null, "Alice", "a@a.com", "dev");
        User saved = new User(4, "Alice", "a@a.com", "dev");
        when(userRepository.save(input)).thenReturn(saved);
        User result = dataStore.addUser(input);
        assertEquals(4, result.getId());
        verify(userRepository).save(input);
    }

    // ── getTasks dispatch ─────────────────────────────────────────────────────

    @Test
    void getTasks_noFilter_callsFindAll() {
        when(taskRepository.findAll()).thenReturn(List.of());
        dataStore.getTasks(null, null);
        verify(taskRepository).findAll();
    }

    @Test
    void getTasks_statusOnly_callsFindByStatus() {
        when(taskRepository.findByStatus("pending")).thenReturn(List.of());
        dataStore.getTasks("pending", null);
        verify(taskRepository).findByStatus("pending");
    }

    @Test
    void getTasks_userIdOnly_callsFindByUserId() {
        when(taskRepository.findByUserId(1)).thenReturn(List.of());
        dataStore.getTasks(null, "1");
        verify(taskRepository).findByUserId(1);
    }

    @Test
    void getTasks_bothFilters_callsFindByStatusAndUserId() {
        when(taskRepository.findByStatusAndUserId("pending", 1)).thenReturn(List.of());
        dataStore.getTasks("pending", "1");
        verify(taskRepository).findByStatusAndUserId("pending", 1);
    }

    @Test
    void getTasks_emptyStringFilter_treatedAsNoFilter() {
        when(taskRepository.findAll()).thenReturn(List.of());
        dataStore.getTasks("", "");
        verify(taskRepository).findAll();
    }

    // ── addTask ───────────────────────────────────────────────────────────────

    @Test
    void addTask_callsSaveAndReturnsSavedEntity() {
        Task input = new Task(null, "New task", "pending", 1);
        Task saved = new Task(4, "New task", "pending", 1);
        when(taskRepository.save(input)).thenReturn(saved);
        Task result = dataStore.addTask(input);
        assertEquals(4, result.getId());
        verify(taskRepository).save(input);
    }

    // ── updateTask ────────────────────────────────────────────────────────────

    @Test
    void updateTask_notFound_returnsNull() {
        when(taskRepository.findById(999)).thenReturn(Optional.empty());
        assertNull(dataStore.updateTask(999, new UpdateTaskRequest()));
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTask_statusOnly_updatesStatusAndSaves() {
        Task existing = new Task(1, "Auth", "pending", 1);
        when(taskRepository.findById(1)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setStatus("completed");
        Task result = dataStore.updateTask(1, req);

        assertEquals("completed", result.getStatus());
        assertEquals("Auth", result.getTitle()); // unchanged
        verify(taskRepository).save(existing);
    }

    @Test
    void updateTask_allFields_updatesAllAndSaves() {
        Task existing = new Task(1, "Auth", "pending", 1);
        when(taskRepository.findById(1)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setTitle("New title");
        req.setStatus("completed");
        req.setUserId(2);
        Task result = dataStore.updateTask(1, req);

        assertEquals("New title", result.getTitle());
        assertEquals("completed", result.getStatus());
        assertEquals(2, result.getUserId());
    }

    @Test
    void updateTask_emptyRequest_savesWithNoChanges() {
        Task existing = new Task(1, "Auth", "pending", 1);
        when(taskRepository.findById(1)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Task result = dataStore.updateTask(1, new UpdateTaskRequest());

        assertEquals("Auth", result.getTitle());
        assertEquals("pending", result.getStatus());
        assertEquals(1, result.getUserId());
    }

    // ── getStats ──────────────────────────────────────────────────────────────

    @Test
    void getStats_aggregatesFromRepositoryCounts() {
        when(userRepository.count()).thenReturn(3L);
        when(taskRepository.count()).thenReturn(3L);
        when(taskRepository.countByStatus("pending")).thenReturn(1L);
        when(taskRepository.countByStatus("in-progress")).thenReturn(1L);
        when(taskRepository.countByStatus("completed")).thenReturn(1L);

        StatsResponse stats = dataStore.getStats();

        assertEquals(3, stats.getUsers().getTotal());
        assertEquals(3, stats.getTasks().getTotal());
        assertEquals(1, stats.getTasks().getPending());
        assertEquals(1, stats.getTasks().getInProgress());
        assertEquals(1, stats.getTasks().getCompleted());
    }

    @Test
    void getStats_emptyDatabase_returnsZeros() {
        when(userRepository.count()).thenReturn(0L);
        when(taskRepository.count()).thenReturn(0L);
        when(taskRepository.countByStatus(any())).thenReturn(0L);

        StatsResponse stats = dataStore.getStats();

        assertEquals(0, stats.getUsers().getTotal());
        assertEquals(0, stats.getTasks().getTotal());
    }
}
