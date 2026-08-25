package com.example.paymentgateway.web;

import com.example.paymentgateway.service.AdminService;
import com.example.paymentgateway.service.PaymentService;
import com.example.paymentgateway.service.ReconciliationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminWebController {

    private final AdminService adminService;
    private final PaymentService paymentService;
    private final ReconciliationService reconciliationService;

    public AdminWebController(AdminService adminService,
                              PaymentService paymentService,
                              ReconciliationService reconciliationService) {
        this.adminService = adminService;
        this.paymentService = paymentService;
        this.reconciliationService = reconciliationService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("summary", adminService.getSummary());
        model.addAttribute("users", adminService.listUsers());
        model.addAttribute("merchants", adminService.listMerchants());
        return "admin/dashboard";
    }

    @GetMapping("/transactions")
    public String transactions(Model model) {
        model.addAttribute("transactions", paymentService.listAllTransactions());
        return "admin/transactions";
    }

    @GetMapping("/reconciliation")
    public String reconciliation(Model model) {
        model.addAttribute("result", reconciliationService.reconcile());
        return "admin/reconciliation";
    }
}
