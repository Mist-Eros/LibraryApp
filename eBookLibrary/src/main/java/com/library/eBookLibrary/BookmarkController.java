package com.library.eBookLibrary;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Arrays;
import java.util.stream.Collectors;

@Controller
public class BookmarkController {

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/toggle-favorite")
    @ResponseBody
    public String toggleFavorite(@RequestParam Long bookId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        User user = userRepository.findByUsername(username).orElseThrow();

        // Parse current favorites
        String currentFavorites = user.getFavoriteBookIds();
        java.util.Set<String> favoritesSet = new java.util.HashSet<>();
        if (currentFavorites != null && !currentFavorites.isEmpty()) {
            favoritesSet.addAll(Arrays.asList(currentFavorites.split(",")));
        }

        // Toggle favorite
        String bookIdStr = String.valueOf(bookId);
        if (favoritesSet.contains(bookIdStr)) {
            favoritesSet.remove(bookIdStr);
        } else {
            favoritesSet.add(bookIdStr);
        }

        // Save back
        user.setFavoriteBookIds(favoritesSet.stream().collect(Collectors.joining(",")));
        userRepository.save(user);

        return favoritesSet.contains(bookIdStr) ? "added" : "removed";
    }
}