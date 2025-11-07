package com.practice.SpringSecEx.service;

import com.practice.SpringSecEx.model.Users;
import com.practice.SpringSecEx.repo.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Random;

@Service
public class OtpService {

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private EmailService emailService;

    private static final int OTP_EXPIRATION_MINUTES = 5;

    public void generateAndSendOtp(Users user) {
        String otp = generateOtp();

        user.setOtp(otp);
        user.setOtpExpiration(LocalDateTime.now().plusMinutes(OTP_EXPIRATION_MINUTES));
        userRepo.save(user);

        System.out.println("=================================");
        System.out.println("🔑 GENERATED OTP: " + otp);
        System.out.println("👤 For user: " + user.getUsername());
        System.out.println("📧 Email: " + user.getEmail());
        System.out.println("⏰ Expires at: " + user.getOtpExpiration());
        System.out.println("=================================");

        emailService.sendOtpEmail(user.getEmail(), otp);
    }

    public boolean verifyOtp(Users user, String otpCode) {
        System.out.println("🔍 ===== VERIFYING OTP =====");
        System.out.println("Stored OTP: [" + user.getOtp() + "]");
        System.out.println("Entered OTP: [" + otpCode + "]");
        System.out.println("Are they equal? " + (otpCode != null && otpCode.equals(user.getOtp())));

        if (otpCode == null || user.getOtp() == null) {
            System.out.println("❌ OTP is null");
            return false;
        }

        // Trim whitespace
        otpCode = otpCode.trim();
        String storedOtp = user.getOtp().trim();

        if (!otpCode.equals(storedOtp)) {
            System.out.println("❌ OTP MISMATCH");
            System.out.println("   Length entered: " + otpCode.length());
            System.out.println("   Length stored: " + storedOtp.length());
            return false;
        }

        if (user.getOtpExpiration() == null) {
            System.out.println("❌ OTP expiration is null");
            return false;
        }

        if (LocalDateTime.now().isAfter(user.getOtpExpiration())) {
            System.out.println("❌ OTP EXPIRED");
            return false;
        }

        // Clear OTP after successful verification
        user.setOtp(null);
        user.setOtpExpiration(null);
        userRepo.save(user);

        System.out.println("✅ OTP VERIFIED SUCCESSFULLY");
        return true;
    }

    private String generateOtp() {
        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }
}
