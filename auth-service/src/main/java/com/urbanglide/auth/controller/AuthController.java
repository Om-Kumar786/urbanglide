package com.urbanglide.auth.controller;

import com.urbanglide.auth.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");

        // Hardcoded demo check for PS018 evaluation
        if ("passenger".equals(username) && "123".equals(password)) {
            String token = jwtUtil.generateToken(username, "ROLE_PASSENGER");
            return ResponseEntity.ok(Map.of(
                    "token", token,
                    "username", username,
                    "role", "ROLE_PASSENGER"
            ));
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid credentials"));
    }

    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(@RequestParam("token") String token) {
        try {
            Claims claims = jwtUtil.validateToken(token);
            return ResponseEntity.ok(Map.of(
                    "status", "VALID",
                    "username", claims.getSubject(),
                    "role", String.valueOf(claims.get("role"))
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "status", "INVALID",
                    "error", e.getMessage()
            ));
        }
    }
}