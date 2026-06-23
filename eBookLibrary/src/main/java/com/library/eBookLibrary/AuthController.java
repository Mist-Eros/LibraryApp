package com.library.eBookLibrary;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class AuthController {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TagRepository tagRepository;

    @GetMapping("/")
    public String home(Model model,
                       @RequestParam(required = false) String search,
                       @RequestParam(required = false) String tag,
                       @RequestParam(required = false) String filter) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isLoggedIn = auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName());

        // Get all tags for the tag filter dropdown
        List<Tag> allTags = tagRepository.findAll();
        model.addAttribute("allTags", allTags);

        if (isLoggedIn) {
            model.addAttribute("loggedIn", true);
            model.addAttribute("username", auth.getName());

            User user = userRepository.findByUsername(auth.getName()).orElse(null);
            String role = user != null ? user.getRole() : "VIEWER";
            model.addAttribute("role", role);

            boolean isOwner = "OWNER".equals(role);
            boolean isEditor = "EDITOR".equals(role);
            boolean isTrusted = "TRUSTED".equals(role);

            model.addAttribute("isOwner", isOwner);
            model.addAttribute("isAdmin", isEditor);
            model.addAttribute("isTrusted", isTrusted);

            // Get user's favorite books
            String favoriteIds = user != null ? user.getFavoriteBookIds() : "";
            List<Long> favoriteIdList = favoriteIds != null && !favoriteIds.isEmpty()
                    ? Arrays.stream(favoriteIds.split(",")).map(Long::parseLong).collect(Collectors.toList())
                    : List.of();
            model.addAttribute("favoriteIds", favoriteIdList);

            // Filter books based on role
            List<Book> books;
            if (isOwner || isEditor || isTrusted) {
                books = bookRepository.findAll();
            } else {
                books = bookRepository.findByRestrictedFalse();
            }

            // Apply search filter (title or author)
            if (search != null && !search.trim().isEmpty()) {
                String searchLower = search.toLowerCase();
                books = books.stream()
                        .filter(b -> b.getTitle().toLowerCase().contains(searchLower) ||
                                b.getAuthor().toLowerCase().contains(searchLower))
                        .collect(Collectors.toList());
            }

            // Apply tag filter
            if (tag != null && !tag.trim().isEmpty()) {
                books = books.stream()
                        .filter(b -> b.getTags().stream().anyMatch(t -> t.getName().equalsIgnoreCase(tag)))
                        .collect(Collectors.toList());
                model.addAttribute("selectedTag", tag);
            }

            // Apply favorites filter
            if ("favorites".equals(filter) && !favoriteIdList.isEmpty()) {
                books = books.stream()
                        .filter(b -> favoriteIdList.contains(b.getId()))
                        .collect(Collectors.toList());
            }

            model.addAttribute("books", books);
            model.addAttribute("currentSearch", search);
            model.addAttribute("currentFilter", filter);
        } else {
            model.addAttribute("loggedIn", false);
            List<Book> books = bookRepository.findByRestrictedFalse();

            if (search != null && !search.trim().isEmpty()) {
                String searchLower = search.toLowerCase();
                books = books.stream()
                        .filter(b -> b.getTitle().toLowerCase().contains(searchLower) ||
                                b.getAuthor().toLowerCase().contains(searchLower))
                        .collect(Collectors.toList());
            }

            if (tag != null && !tag.trim().isEmpty()) {
                books = books.stream()
                        .filter(b -> b.getTags().stream().anyMatch(t -> t.getName().equalsIgnoreCase(tag)))
                        .collect(Collectors.toList());
                model.addAttribute("selectedTag", tag);
            }

            model.addAttribute("books", books);
            model.addAttribute("currentSearch", search);
        }

        return "home";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@RequestParam String username,
                               @RequestParam String password,
                               Model model) {
        if (userRepository.existsByUsername(username)) {
            model.addAttribute("error", "Username already exists!");
            return "register";
        }

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setPassword(passwordEncoder.encode(password));
        newUser.setRole("VIEWER");
        newUser.setApproved(false);

        userRepository.save(newUser);

        model.addAttribute("message", "Registration successful! Wait for admin approval.");
        return "login";
    }

    @GetMapping("/profile")
    public String profile(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElseThrow();

        boolean isOwner = "OWNER".equals(user.getRole());

        model.addAttribute("username", user.getUsername());
        model.addAttribute("role", user.getRole());
        model.addAttribute("isOwner", isOwner);

        return "profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam(required = false) String newUsername,
                                @RequestParam(required = false) String currentPassword,
                                @RequestParam(required = false) String newPassword,
                                Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElseThrow();

        boolean isOwner = "OWNER".equals(user.getRole());

        // Verify current password
        if (currentPassword != null && !currentPassword.isEmpty()) {
            if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
                model.addAttribute("error", "Current password is incorrect");
                model.addAttribute("username", user.getUsername());
                model.addAttribute("role", user.getRole());
                model.addAttribute("isOwner", isOwner);
                return "profile";
            }

            // Update password
            if (newPassword != null && !newPassword.isEmpty()) {
                user.setPassword(passwordEncoder.encode(newPassword));
            }
        }

        // Update username
        if (newUsername != null && !newUsername.isEmpty() && !newUsername.equals(user.getUsername())) {
            if (userRepository.existsByUsername(newUsername)) {
                model.addAttribute("error", "Username already taken");
                model.addAttribute("username", user.getUsername());
                model.addAttribute("role", user.getRole());
                model.addAttribute("isOwner", isOwner);
                return "profile";
            } else {
                user.setUsername(newUsername);
            }
        }

        userRepository.save(user);
        model.addAttribute("message", "Profile updated successfully!");
        model.addAttribute("username", user.getUsername());
        model.addAttribute("role", user.getRole());
        model.addAttribute("isOwner", isOwner);

        return "profile";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        model.addAttribute("username", username);
        return "dashboard";
    }

    @GetMapping("/add")
    public String addBookForm(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElse(null);
        String role = user != null ? user.getRole() : "VIEWER";

        List<Tag> allTags = tagRepository.findAll();

        model.addAttribute("username", username);
        model.addAttribute("role", role);
        model.addAttribute("allTags", allTags);
        return "add-book";
    }
}