package com.projectpilot;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
public class PasswordGenerator {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String raw = args.length > 0 ? args[0] : "ChangeMe#2026!";
        String hash = encoder.encode(raw);
        System.out.println("Raw password: " + raw);
        System.out.println("Hash: " + hash);
        System.out.println("Verify: " + encoder.matches(raw, hash));
    }
}
