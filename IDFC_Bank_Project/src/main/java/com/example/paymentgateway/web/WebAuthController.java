package com.example.paymentgateway.web;

import com.example.paymentgateway.dto.RegisterRequest;
import com.example.paymentgateway.entity.Role;
import com.example.paymentgateway.exception.BadRequestException;
import com.example.paymentgateway.exception.ConflictException;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WebAuthController {

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public WebAuthController(AuthService authService,
                             AuthenticationManager authenticationManager,
                             SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/")
    public String home() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof UserPrincipal principal) {
            return redirectForRole(principal.getRole());
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            Model model) {
        if (error != null) {
            model.addAttribute("error", "access".equals(error)
                    ? "You do not have access to that page."
                    : "Invalid email or password.");
        }
        if (logout != null) {
            model.addAttribute("message", "You have been logged out.");
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email,
                        @RequestParam String password,
                        HttpServletRequest request,
                        HttpServletResponse response,
                        RedirectAttributes redirectAttributes) {
        try {
            establishSession(email, password, request, response);
            UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            return redirectForRole(principal.getRole());
        } catch (BadCredentialsException ex) {
            redirectAttributes.addFlashAttribute("error", "Invalid email or password.");
            return "redirect:/login";
        }
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("roles", new Role[]{Role.CUSTOMER, Role.MERCHANT, Role.ADMIN});
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String name,
                           @RequestParam String email,
                           @RequestParam String password,
                           @RequestParam Role role,
                           @RequestParam(required = false) String merchantCategory,
                           HttpServletRequest request,
                           HttpServletResponse response,
                           RedirectAttributes redirectAttributes) {
        try {
            RegisterRequest form = new RegisterRequest();
            form.setName(name);
            form.setEmail(email);
            form.setPassword(password);
            form.setRole(role);
            form.setMerchantCategory(merchantCategory);
            authService.register(form);

            establishSession(email, password, request, response);
            UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            redirectAttributes.addFlashAttribute("message", "Registration successful.");
            return redirectForRole(principal.getRole());
        } catch (ConflictException | BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/register";
        }
    }

    private void establishSession(String email, String password,
                                  HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email.trim().toLowerCase(), password));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    private String redirectForRole(Role role) {
        return switch (role) {
            case CUSTOMER -> "redirect:/customer/dashboard";
            case MERCHANT -> "redirect:/merchant/dashboard";
            case ADMIN -> "redirect:/admin/dashboard";
        };
    }
}
