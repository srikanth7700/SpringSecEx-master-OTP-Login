package com.practice.SpringSecEx.controller;

import com.practice.SpringSecEx.model.Users;
import com.practice.SpringSecEx.repo.UserRepo;
import com.practice.SpringSecEx.service.JwtService;
import com.practice.SpringSecEx.service.OtpService;
import com.practice.SpringSecEx.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@CrossOrigin(origins = "http://localhost:3000", allowedHeaders = "*", allowCredentials = "true")
public class UserController {

    @Autowired
    private UserService service;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private AuthenticationManager authManager;

    @Autowired
    private JwtService jwtservice;

    @Autowired
    private OtpService otpService;

    @GetMapping("/")
    public List<Users> greeting() {
        return service.getalltheuser();
    }

    @GetMapping("/csrf-token")
    public Object csrftoken(HttpServletRequest request) {
        return request.getAttribute("_csrf");
    }

    private BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(15);

    @PostMapping("/register")
    public Users register(@RequestBody Users user) {
        user.setPassword(encoder.encode(user.getPassword()));
        return service.register(user);
    }

    /**
     * Step 1: Login - Verify credentials and send OTP to email
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Users user) {
        Map<String, Object> response = new HashMap<>();

        try {
            Authentication authentication = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getUsername(), user.getPassword())
            );

            if (authentication.isAuthenticated()) {
                Optional<Users> userOptional = userRepo.findByUsername(user.getUsername());

                if (!userOptional.isPresent()) {
                    response.put("error_msg", "User not found");
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
                }

                Users dbUser = userOptional.get();

                if (dbUser.getEmail() == null || dbUser.getEmail().isEmpty()) {
                    response.put("error_msg", "No email registered for this account");
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
                }

                otpService.generateAndSendOtp(dbUser);

                String tempToken = jwtservice.generatetoken(user.getUsername());

                response.put("mfaEnabled", true);
                response.put("tempToken", tempToken);
                response.put("message", "OTP sent to your email: " + maskEmail(dbUser.getEmail()));

                return ResponseEntity.ok(response);
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.put("error_msg", "Invalid username or password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        response.put("error_msg", "Authentication failed");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }


    /**
     * Step 2: Verify OTP and return final JWT token
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, String> request) {

        Map<String, Object> response = new HashMap<>();

        try {
            System.out.println("📥 ===== OTP VERIFICATION STARTED =====");

            String tempToken = authHeader.replace("Bearer ", "");
            System.out.println("🔑 Temp Token: " + tempToken);

            String username = jwtservice.extractUsername(tempToken);
            System.out.println("👤 Extracted Username: " + username);

            if (username == null) {
                System.out.println("❌ Username extraction failed");
                response.put("error_msg", "Invalid token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Fetch fresh user data from database
            Optional<Users> userOptional = userRepo.findByUsername(username);
            if (!userOptional.isPresent()) {
                System.out.println("❌ User not found in database");
                response.put("error_msg", "User not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            Users user = userOptional.get();
            String otpCode = request.get("otp");

            System.out.println("🔢 OTP from frontend: " + otpCode);
            System.out.println("🔢 OTP from database: " + user.getOtp());
            System.out.println("⏰ OTP expiration: " + user.getOtpExpiration());
            System.out.println("⏰ Current time: " + java.time.LocalDateTime.now());

            // Verify OTP
            boolean isValidOtp = otpService.verifyOtp(user, otpCode);

            if (isValidOtp) {
                // Generate final JWT token
                String jwtToken = jwtservice.generatetoken(user.getUsername());
                response.put("jwt_token", jwtToken);
                response.put("message", "Login successful");
                System.out.println("✅ OTP VERIFIED - Sending JWT token");
                return ResponseEntity.ok(response);
            } else {
                response.put("error_msg", "Invalid or expired OTP");
                System.out.println("❌ OTP VERIFICATION FAILED");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

        } catch (Exception e) {
            System.err.println("❌ Exception in OTP verification:");
            e.printStackTrace();
            response.put("error_msg", "OTP verification failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }


    /**
     * Mask email for security
     */
    private String maskEmail(String email) {
        if (email == null || email.length() < 5) {
            return "***@***.com";
        }
        int atIndex = email.indexOf('@');
        if (atIndex > 3) {
            return email.substring(0, 3) + "***" + email.substring(atIndex);
        }
        return email;
    }
}
