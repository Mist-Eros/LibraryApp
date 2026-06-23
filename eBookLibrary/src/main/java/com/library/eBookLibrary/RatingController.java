package com.library.eBookLibrary;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
public class RatingController {

    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @PostMapping("/rate/{bookId}")
    public Map<String, Object> rateBook(@PathVariable Long bookId, @RequestParam int stars) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElseThrow();

        Rating existingRating = ratingRepository.findByUserIdAndBookId(user.getId(), bookId).orElse(null);

        if (existingRating != null) {
            existingRating.setStars(stars);
            ratingRepository.save(existingRating);
        } else {
            Rating newRating = new Rating();
            newRating.setUserId(user.getId());
            newRating.setBookId(bookId);
            newRating.setStars(stars);
            ratingRepository.save(newRating);
        }

        Double averageRating = ratingRepository.getAverageRatingForBook(bookId);
        long ratingCount = ratingRepository.countByBookId(bookId);

        Map<String, Object> response = new HashMap<>();
        response.put("averageRating", averageRating != null ? averageRating : 0.0);
        response.put("ratingCount", ratingCount);
        response.put("userRating", stars);

        return response;
    }

    @GetMapping("/rating/{bookId}")
    public Map<String, Object> getBookRating(@PathVariable Long bookId) {
        Double averageRating = ratingRepository.getAverageRatingForBook(bookId);
        long ratingCount = ratingRepository.countByBookId(bookId);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isLoggedIn = auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName());

        Map<String, Object> response = new HashMap<>();
        response.put("averageRating", averageRating != null ? averageRating : 0.0);
        response.put("ratingCount", ratingCount);

        if (isLoggedIn) {
            User user = userRepository.findByUsername(auth.getName()).orElse(null);
            if (user != null) {
                Rating userRating = ratingRepository.findByUserIdAndBookId(user.getId(), bookId).orElse(null);
                response.put("userRating", userRating != null ? userRating.getStars() : 0);
            }
        }

        return response;
    }
}