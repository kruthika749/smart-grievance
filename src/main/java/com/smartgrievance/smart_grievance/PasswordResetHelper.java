
package com.smartgrievance.smart_grievance;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordResetHelper {

    public static void main(String[] args) {
        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String newPassword = "Admin@12345";

        System.out.println("BCrypt hash:");
        System.out.println(encoder.encode(newPassword));
    }
}

