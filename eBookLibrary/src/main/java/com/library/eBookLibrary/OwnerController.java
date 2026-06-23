package com.library.eBookLibrary;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Comparator;
import java.util.List;

@Controller
public class OwnerController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/owner/users")
    public String manageUsers(Model model) {
        List<User> allUsers = userRepository.findAll();

        // Sort by role priority then by username alphabetically
        allUsers.sort(Comparator
                .comparingInt((User user) -> {
                    String role = user.getRole();
                    // Owner first (priority 1), then Editor (2), Trusted (3), Viewer (4)
                    switch (role) {
                        case "OWNER": return 1;
                        case "EDITOR": return 2;
                        case "TRUSTED": return 3;
                        case "VIEWER": return 4;
                        default: return 5;
                    }
                })
                .thenComparing(User::getUsername, String.CASE_INSENSITIVE_ORDER)
        );

        model.addAttribute("users", allUsers);
        return "owner-users";
    }

    @PostMapping("/owner/update-user")
    public String updateUser(@RequestParam Long userId,
                             @RequestParam String role,
                             @RequestParam boolean approved) {
        User user = userRepository.findById(userId).orElseThrow();
        user.setRole(role);
        user.setApproved(approved);
        userRepository.save(user);
        return "redirect:/owner/users";
    }

    @PostMapping("/owner/delete-user")
    public String deleteUser(@RequestParam Long userId) {
        userRepository.deleteById(userId);
        return "redirect:/owner/users";
    }
}