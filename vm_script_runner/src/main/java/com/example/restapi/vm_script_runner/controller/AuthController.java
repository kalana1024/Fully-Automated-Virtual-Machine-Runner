package com.example.restapi.vm_script_runner.controller;

import com.example.restapi.vm_script_runner.model.RefreshRequest;
import com.example.restapi.vm_script_runner.model.TokenResponse;
import com.example.restapi.vm_script_runner.model.User;
import com.example.restapi.vm_script_runner.repository.UserRepository;
import com.example.restapi.vm_script_runner.service.EmailService;
import com.example.restapi.vm_script_runner.service.JwtService;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import com.warrenstrange.googleauth.GoogleAuthenticatorQRGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EmailService emailService;



    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        SecurityContextHolder.getContext().setAuthentication(auth);

        User user = userRepository.findByUsername(request.getUsername()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(403).body("User not found.");
        }

        // Validate 2FA TOTP Code
        GoogleAuthenticator gAuth = new GoogleAuthenticator();
        boolean codeValid = gAuth.authorize(user.getTotpSecret(), Integer.parseInt(request.getTotpCode()));

        if (!codeValid) {
            return ResponseEntity.status(403).body("Invalid 2FA code.");
        }

        String accessToken = jwtService.generateToken(request.getUsername());
        String refreshToken = jwtService.generateRefreshToken(request.getUsername());

        return ResponseEntity.ok(new TokenResponse(accessToken, refreshToken));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody LoginRequest request) {
        System.out.println("📩 Received registration: " + request.getUsername() + ", " + request.getEmail());

        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            return ResponseEntity.status(400).body("{\"error\": \"Username already exists.\"}");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());

        GoogleAuthenticator gAuth = new GoogleAuthenticator();
        GoogleAuthenticatorKey key = gAuth.createCredentials();
        user.setTotpSecret(key.getKey());

        userRepository.save(user);
        System.out.println("✅ User registered: " + request.getUsername());

        String qrUrl = GoogleAuthenticatorQRGenerator.getOtpAuthURL("VM-ScriptRunner", user.getUsername(), key);

        try {
            emailService.send(user.getEmail(), "🔐 Scan this to set up 2FA",
                    "Hello " + user.getUsername() + ", scan this QR in Google Authenticator:\n\n" + qrUrl);
        } catch (Exception e) {
            System.err.println("📛 Email failed: " + e.getMessage());
        }

        // Return response as JSON with message and QR code URL
        return ResponseEntity.ok(new HashMap<String, Object>() {{
            put("message", "User registered successfully.");
            put("qrCodeUrl", qrUrl);
        }});
    }




    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refreshToken(@RequestBody RefreshRequest request) {
        String username = jwtService.extractUsername(request.getRefreshToken());

        if (username != null && !jwtService.isTokenExpired(request.getRefreshToken())) {
            String newAccessToken = jwtService.generateToken(username);
            return ResponseEntity.ok(new TokenResponse(newAccessToken, request.getRefreshToken()));
        } else {
            return ResponseEntity.status(403).body(null);  // Forbidden if refresh token is invalid or expired
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> getProfile(Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).body("Unauthorized");

        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElse(null);

        if (user == null) return ResponseEntity.status(404).body("User not found");

        Map<String, Object> profile = new HashMap<>();
        profile.put("username", user.getUsername());
        profile.put("email", user.getEmail());
        // You can add other profile details here if needed
        return ResponseEntity.ok(profile);
    }
    // In AuthController.java

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpServletResponse.SC_BAD_REQUEST).body("No token provided");
        }

        String jwt = authHeader.substring(7);
        // You might want to add logic here to blacklist or invalidate the JWT if using a blacklisting mechanism

        return ResponseEntity.ok("User logged out successfully");
    }


}
