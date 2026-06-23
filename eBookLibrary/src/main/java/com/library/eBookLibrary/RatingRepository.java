package com.library.eBookLibrary;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    Optional<Rating> findByUserIdAndBookId(Long userId, Long bookId);

    @Query("SELECT AVG(r.stars) FROM Rating r WHERE r.bookId = ?1")
    Double getAverageRatingForBook(Long bookId);

    long countByBookId(Long bookId);
}