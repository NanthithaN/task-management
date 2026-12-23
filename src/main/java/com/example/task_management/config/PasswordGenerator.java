package com.example.task_management.config;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordGenerator {
    public static void main(String[] args) {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String password = "Task@123456";
        String hash = encoder.encode(password);

        System.out.println("Generated hash: " + hash);
        System.out.println("Verification: " +
                encoder.matches(password, hash));
    }
}