package io.copaw4j.core.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // Simple in-memory auth for now
    private static String username = null;
    private static String password = null;
    private static String token = null;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String user = body.get("username");
        String pass = body.get("password");

        if (username == null) {
            // Auth disabled
            return ResponseEntity.ok(Map.of("token", "", "username", ""));
        }

        if (user.equals(username) && pass.equals(password)) {
            return ResponseEntity.ok(Map.of("token", token, "username", user));
        }
        return ResponseEntity.status(401).body(Map.of("detail", "Invalid credentials"));
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> authStatus() {
        return ResponseEntity.ok(Map.of(
            "enabled", username != null,
            "has_users", username != null
        ));
    }

    @GetMapping("/verify")
    public ResponseEntity<?> verify(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (username == null) {
            return ResponseEntity.ok(Map.of("valid", true, "username", ""));
        }
        if (auth == null || !auth.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("detail", "No token provided"));
        }
        String t = auth.substring(7);
        if (t.equals(token)) {
            return ResponseEntity.ok(Map.of("valid", true, "username", username));
        }
        return ResponseEntity.status(401).body(Map.of("detail", "Invalid or expired token"));
    }
}
