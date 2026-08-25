package com.example.paymentgateway.web;

import com.example.paymentgateway.dto.PaymentRequest;
import com.example.paymentgateway.dto.RefundRequest;
import com.example.paymentgateway.exception.DuplicateIdempotencyKeyException;
import com.example.paymentgateway.exception.InsufficientBalanceException;
import com.example.paymentgateway.exception.InvalidRefundException;
import com.example.paymentgateway.exception.ResourceNotFoundException;
import com.example.paymentgateway.security.SecurityUtils;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.service.CustomerService;
import com.example.paymentgateway.service.MerchantService;
import com.example.paymentgateway.service.PaymentService;
import com.example.paymentgateway.service.RefundService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.UUID;

@Controller
@RequestMapping("/customer")
public class CustomerWebController {

    private final CustomerService customerService;
    private final PaymentService paymentService;
    private final MerchantService merchantService;
    private final RefundService refundService;

    public CustomerWebController(CustomerService customerService,
                                 PaymentService paymentService,
                                 MerchantService merchantService,
                                 RefundService refundService) {
        this.customerService = customerService;
        this.paymentService = paymentService;
        this.merchantService = merchantService;
        this.refundService = refundService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        UserPrincipal principal = SecurityUtils.currentUser();
        model.addAttribute("profile", customerService.getProfile(principal));
        model.addAttribute("account", customerService.getAccount(principal));
        model.addAttribute("transactions", paymentService.listCustomerTransactions(principal));
        return "customer/dashboard";
    }

    @GetMapping("/pay")
    public String payForm(Model model) {
        UserPrincipal principal = SecurityUtils.currentUser();
        model.addAttribute("account", customerService.getAccount(principal));
        model.addAttribute("merchants", merchantService.listActiveMerchants());
        model.addAttribute("suggestedKey", "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        return "customer/pay";
    }

    @PostMapping("/pay")
    public String pay(@RequestParam Long merchantId,
                      @RequestParam BigDecimal amount,
                      @RequestParam String idempotencyKey,
                      RedirectAttributes redirectAttributes) {
        UserPrincipal principal = SecurityUtils.currentUser();
        try {
            PaymentRequest request = new PaymentRequest();
            request.setMerchantId(merchantId);
            request.setAmount(amount);
            request.setCurrency("INR");
            request.setIdempotencyKey(idempotencyKey.trim());
            var result = paymentService.processPayment(principal, request);
            redirectAttributes.addFlashAttribute("message",
                    "Payment successful: " + result.getTransactionReference()
                            + " — ₹" + result.getAmount());
            return "redirect:/customer/dashboard";
        } catch (InsufficientBalanceException | DuplicateIdempotencyKeyException
                 | ResourceNotFoundException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/customer/pay";
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage() != null ? ex.getMessage() : "Payment failed");
            return "redirect:/customer/pay";
        }
    }

    @GetMapping("/transactions")
    public String transactions(Model model) {
        UserPrincipal principal = SecurityUtils.currentUser();
        model.addAttribute("transactions", paymentService.listCustomerTransactions(principal));
        return "customer/transactions";
    }

    @GetMapping("/refund")
    public String refundForm(Model model) {
        UserPrincipal principal = SecurityUtils.currentUser();
        model.addAttribute("transactions", paymentService.listCustomerTransactions(principal));
        return "customer/refund";
    }

    @PostMapping("/refund")
    public String refund(@RequestParam String transactionId,
                         @RequestParam BigDecimal amount,
                         RedirectAttributes redirectAttributes) {
        UserPrincipal principal = SecurityUtils.currentUser();
        try {
            RefundRequest request = new RefundRequest();
            request.setTransactionId(transactionId.trim());
            request.setAmount(amount);
            var result = refundService.processRefund(principal, request);
            redirectAttributes.addFlashAttribute("message",
                    "Refund successful: " + result.getRefundReference()
                            + " — ₹" + result.getAmount());
            return "redirect:/customer/dashboard";
        } catch (InvalidRefundException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/customer/refund";
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage() != null ? ex.getMessage() : "Refund failed");
            return "redirect:/customer/refund";
        }
    }
}
