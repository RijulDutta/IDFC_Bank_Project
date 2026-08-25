package com.example.paymentgateway.web;

import com.example.paymentgateway.security.SecurityUtils;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.service.MerchantService;
import com.example.paymentgateway.service.PaymentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/merchant")
public class MerchantWebController {

    private final MerchantService merchantService;
    private final PaymentService paymentService;

    public MerchantWebController(MerchantService merchantService, PaymentService paymentService) {
        this.merchantService = merchantService;
        this.paymentService = paymentService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        UserPrincipal principal = SecurityUtils.currentUser();
        model.addAttribute("profile", merchantService.getProfile(principal));
        model.addAttribute("summary", merchantService.getSummary(principal));
        model.addAttribute("transactions", paymentService.listMerchantTransactions(principal));
        return "merchant/dashboard";
    }

    @GetMapping("/transactions")
    public String transactions(Model model) {
        UserPrincipal principal = SecurityUtils.currentUser();
        model.addAttribute("transactions", paymentService.listMerchantTransactions(principal));
        return "merchant/transactions";
    }
}
