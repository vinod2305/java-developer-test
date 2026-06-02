package com.developer.test.controller;

import com.developer.test.dto.CreateUserRequest;
import com.developer.test.dto.ErrorResponse;
import com.developer.test.dto.UsersResponse;
import com.developer.test.model.User;
import com.developer.test.service.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for user management.
 *
 * <p>Validation is performed inline (rather than via {@code @Valid} + {@code @ControllerAdvice})
 * so that each field produces a specific, human-readable error message instead of
 * a generic constraint-violation response.
 */
@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private final DataStore dataStore;

    public UserController(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * GET /api/users
     *
     * @return all users wrapped in a {@link UsersResponse} with a count field
     */
    @GetMapping
    public ResponseEntity<UsersResponse> getUsers() {
        List<User> users = dataStore.getUsers();
        return ResponseEntity.ok(new UsersResponse(users, users.size()));
    }

    /**
     * GET /api/users/{id}
     *
     * @return 200 with the user, or 404 with an error body if not found
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable int id) {
        User user = dataStore.getUserById(id);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("User not found"));
        }
        return ResponseEntity.ok(user);
    }

    /**
     * POST /api/users — creates a new user.
     *
     * <p>Required fields: {@code name}, {@code email} (must contain {@code @} and {@code .}),
     * {@code role}. Returns 201 with the created user on success, or 400 with an
     * {@link ErrorResponse} describing the first failing validation rule.
     */
    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody CreateUserRequest req) {
        if (isBlank(req.getName())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Name is required"));
        }
        if (isBlank(req.getEmail())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Email is required"));
        }
        if (!isValidEmail(req.getEmail())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Invalid email format"));
        }
        if (isBlank(req.getRole())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Role is required"));
        }

        User user = new User(0, req.getName().trim(), req.getEmail().trim(), req.getRole().trim());
        User created = dataStore.addUser(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Basic email check: must contain {@code @} with a {@code .} after it. */
    private boolean isValidEmail(String email) {
        return email.contains("@") && email.contains(".")
                && email.indexOf("@") < email.lastIndexOf(".");
    }
}
