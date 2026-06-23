package com.library.eBookLibrary;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('EDITOR')")
    public String manageUsers(Model model) {
        List<User> pendingUsers = userRepository.findAll().stream()
                .filter(u -> !u.isApproved())
                .toList();
        List<User> approvedUsers = userRepository.findAll().stream()
                .filter(User::isApproved)
                .toList();

        model.addAttribute("pendingUsers", pendingUsers);
        model.addAttribute("approvedUsers", approvedUsers);
        return "admin-users";
    }

    @PostMapping("/admin/approve")
    @PreAuthorize("hasRole('EDITOR')")
    public String approveUser(@RequestParam Long userId,
                              @RequestParam String role) {
        User user = userRepository.findById(userId).orElseThrow();
        user.setApproved(true);
        user.setRole(role);  // VIEWER, TRUSTED, or EDITOR
        userRepository.save(user);
        return "redirect:/admin/users";
    }
}