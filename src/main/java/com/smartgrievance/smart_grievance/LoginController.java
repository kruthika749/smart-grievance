
package com.smartgrievance.smart_grievance;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoginController {

    private final UserRepository userRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public LoginController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Login
    @PostMapping("/login")
    public Map<String, Object> login(
            @RequestParam String mobile,
            @RequestParam String password,
            HttpServletRequest request,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        Optional<User> optionalUser =
                userRepository.findByMobile(mobile);

        // Check whether the user exists.
        if (optionalUser.isEmpty()) {

            response.put("success", false);
            response.put(
                    "message",
                    "Invalid mobile number or password."
            );

            return response;
        }

        User user = optionalUser.get();

        // Verify the submitted password.
        if (!passwordEncoder.matches(
                password,
                user.getPassword())) {

            response.put("success", false);
            response.put(
                    "message",
                    "Invalid mobile number or password."
            );

            return response;
        }

        // Prevent session fixation.
        request.changeSessionId();

        // Store user details in the session.
        session.setAttribute(
                "loggedInUserId",
                user.getId()
        );

        session.setAttribute(
                "loggedInUserName",
                user.getName()
        );

        session.setAttribute(
                "loggedInUserRole",
                user.getRole()
        );

        // Login response.
        response.put("success", true);
        response.put("message", "Login successful!");
        response.put("userId", user.getId());
        response.put("name", user.getName());
        response.put("role", user.getRole());

        return response;
    }

    // Check login session
    @GetMapping("/session")
    public Map<String, Object> getSession(
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        Object userId =
                session.getAttribute("loggedInUserId");

        Object role =
                session.getAttribute("loggedInUserRole");

        response.put(
                "loggedIn",
                userId != null
        );

        response.put(
                "role",
                role != null ? role.toString() : ""
        );

        return response;
    }

    // Generate admin password hash
    @Bean
    public CommandLineRunner generateAdminPasswordHash() {

        return args -> {

            BCryptPasswordEncoder encoder =
                    new BCryptPasswordEncoder();

            System.out.println("ADMIN PASSWORD HASH:");

            System.out.println(
                    encoder.encode("Admin@12345")
            );
        };
    }
}
