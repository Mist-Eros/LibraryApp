package com.library.eBookLibrary;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {
    // Get all public books (not restricted)
    List<Book> findByRestrictedFalse();

    // Get all books (for admins and trusted)
    List<Book> findAll();

    // Get restricted books only
    List<Book> findByRestrictedTrue();
}