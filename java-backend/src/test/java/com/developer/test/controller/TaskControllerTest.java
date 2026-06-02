package com.developer.test.controller;

import com.developer.test.model.Task;
import com.developer.test.service.DataStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    DataStore dataStore;

    // ── GET /api/tasks ───────────────────────────────────────────────────────

    @Test
    void getTasks_noFilter_returns200WithAllTasks() throws Exception {
        when(dataStore.getTasks(null, null)).thenReturn(List.of(
                new Task(1, "Implement authentication", "pending", 1),
                new Task(2, "Design UI", "in-progress", 2),
                new Task(3, "Review changes", "completed", 3)
        ));

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.tasks[0].id").value(1))
                .andExpect(jsonPath("$.tasks[0].status").value("pending"));
    }

    @Test
    void getTasks_filterByStatus_returnsMatchingTasks() throws Exception {
        when(dataStore.getTasks(eq("pending"), any())).thenReturn(List.of(
                new Task(1, "Implement authentication", "pending", 1)
        ));

        mockMvc.perform(get("/api/tasks?status=pending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.tasks[0].status").value("pending"));
    }

    @Test
    void getTasks_filterByUserId_returnsMatchingTasks() throws Exception {
        when(dataStore.getTasks(any(), eq("1"))).thenReturn(List.of(
                new Task(1, "Implement authentication", "pending", 1)
        ));

        mockMvc.perform(get("/api/tasks?userId=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.tasks[0].userId").value(1));
    }

    // ── POST /api/tasks — success ────────────────────────────────────────────

    @Test
    void createTask_valid_returns201WithCreatedTask() throws Exception {
        Task created = new Task(4, "New task", "pending", 1);
        when(dataStore.userExists(1)).thenReturn(true);
        when(dataStore.addTask(any(Task.class))).thenReturn(created);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"New task\",\"status\":\"pending\",\"userId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.title").value("New task"))
                .andExpect(jsonPath("$.status").value("pending"))
                .andExpect(jsonPath("$.userId").value(1));
    }

    @Test
    void createTask_withInProgressStatus_returns201() throws Exception {
        Task created = new Task(4, "Task", "in-progress", 1);
        when(dataStore.userExists(1)).thenReturn(true);
        when(dataStore.addTask(any(Task.class))).thenReturn(created);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Task\",\"status\":\"in-progress\",\"userId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("in-progress"));
    }

    // ── POST /api/tasks — title validation ───────────────────────────────────

    @Test
    void createTask_blankTitle_returns400() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"status\":\"pending\",\"userId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Title is required"));
    }

    @Test
    void createTask_missingTitle_returns400() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"pending\",\"userId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Title is required"));
    }

    // ── POST /api/tasks — status validation ──────────────────────────────────

    @Test
    void createTask_invalidStatus_returns400() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Task\",\"status\":\"done\",\"userId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Status must be one of: pending, in-progress, completed"));
    }

    @Test
    void createTask_missingStatus_returns400() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Task\",\"userId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Status is required"));
    }

    // ── POST /api/tasks — userId validation ──────────────────────────────────

    @Test
    void createTask_missingUserId_returns400() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Task\",\"status\":\"pending\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("UserId is required"));
    }

    @Test
    void createTask_nonExistentUserId_returns400() throws Exception {
        when(dataStore.userExists(999)).thenReturn(false);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Task\",\"status\":\"pending\",\"userId\":999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("User not found"));
    }

    // ── PUT /api/tasks/{id} — success ────────────────────────────────────────

    @Test
    void updateTask_statusOnly_returns200WithUnchangedTitle() throws Exception {
        Task updated = new Task(1, "Implement authentication", "completed", 1);
        when(dataStore.updateTask(eq(1), any())).thenReturn(updated);

        mockMvc.perform(put("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"completed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.title").value("Implement authentication"));
    }

    @Test
    void updateTask_allFields_returns200() throws Exception {
        Task updated = new Task(1, "Updated title", "completed", 2);
        when(dataStore.userExists(2)).thenReturn(true);
        when(dataStore.updateTask(eq(1), any())).thenReturn(updated);

        mockMvc.perform(put("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated title\",\"status\":\"completed\",\"userId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"))
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.userId").value(2));
    }

    // ── PUT /api/tasks/{id} — not found ──────────────────────────────────────

    @Test
    void updateTask_notFound_returns404() throws Exception {
        when(dataStore.updateTask(eq(999), any())).thenReturn(null);

        mockMvc.perform(put("/api/tasks/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"completed\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Task not found"));
    }

    // ── PUT /api/tasks/{id} — validation ─────────────────────────────────────

    @Test
    void updateTask_invalidStatus_returns400() throws Exception {
        mockMvc.perform(put("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"wrong\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Status must be one of: pending, in-progress, completed"));
    }

    @Test
    void updateTask_nonExistentUserId_returns400() throws Exception {
        when(dataStore.userExists(999)).thenReturn(false);

        mockMvc.perform(put("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("User not found"));
    }
}
