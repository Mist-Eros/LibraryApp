package com.library.eBookLibrary;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
public class BookController {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private TagRepository tagRepository;

    @PostMapping("/add")
    public String addBook(@RequestParam String title,
                          @RequestParam(required = false) String author,
                          @RequestParam(required = false) String coverPath,
                          @RequestParam(required = false) String whyBlurb,
                          @RequestParam(value = "restricted", required = false) String restricted,
                          @RequestParam(value = "mediaType", required = false) String mediaType,
                          @RequestParam(value = "pdfPath", required = false) String pdfPath,
                          @RequestParam(value = "audioPath", required = false) String audioPath,
                          @RequestParam(value = "tags", required = false) String tagsString) {

        Book book = new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setCoverPath(coverPath);
        book.setWhyBlurb(whyBlurb);
        book.setRestricted(restricted != null);

        if ("pdf".equals(mediaType)) {
            book.setPdfPath(pdfPath);
            book.setAudioPath(null);
        } else if ("audio".equals(mediaType)) {
            book.setAudioPath(audioPath);
            book.setPdfPath(null);
        }

        // Handle tags from comma-separated string
        if (tagsString != null && !tagsString.trim().isEmpty()) {
            Set<Tag> tagSet = new HashSet<>();
            String[] tagNames = tagsString.split(",");
            for (String tagName : tagNames) {
                String trimmedName = tagName.trim().toLowerCase();
                if (!trimmedName.isEmpty()) {
                    Tag tag = tagRepository.findByName(trimmedName)
                            .orElseGet(() -> {
                                Tag newTag = new Tag(trimmedName);
                                return tagRepository.save(newTag);
                            });
                    tagSet.add(tag);
                }
            }
            book.setTags(tagSet);
        }

        bookRepository.save(book);
        return "redirect:/";
    }

    @GetMapping("/edit/{id}")
    public String editBookForm(@PathVariable Long id, Model model) {
        Book book = bookRepository.findById(id).orElseThrow();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        List<Tag> allTags = tagRepository.findAll();

        // Get current tag names as comma-separated string
        String currentTags = book.getTags().stream()
                .map(Tag::getName)
                .reduce((a, b) -> a + "," + b)
                .orElse("");

        model.addAttribute("book", book);
        model.addAttribute("username", username);
        model.addAttribute("allTags", allTags);
        model.addAttribute("currentTags", currentTags);
        return "edit-book";
    }

    @PostMapping("/edit/{id}")
    public String updateBook(@PathVariable Long id,
                             @RequestParam String title,
                             @RequestParam(required = false) String author,
                             @RequestParam(required = false) String coverPath,
                             @RequestParam(required = false) String whyBlurb,
                             @RequestParam(value = "restricted", required = false) String restricted,
                             @RequestParam(value = "mediaType", required = false) String mediaType,
                             @RequestParam(value = "pdfPath", required = false) String pdfPath,
                             @RequestParam(value = "audioPath", required = false) String audioPath,
                             @RequestParam(value = "tags", required = false) String tagsString) {

        Book existingBook = bookRepository.findById(id).orElseThrow();

        existingBook.setTitle(title);
        existingBook.setAuthor(author);
        existingBook.setCoverPath(coverPath);
        existingBook.setWhyBlurb(whyBlurb);
        existingBook.setRestricted(restricted != null);

        if ("pdf".equals(mediaType)) {
            existingBook.setPdfPath(pdfPath);
            existingBook.setAudioPath(null);
        } else if ("audio".equals(mediaType)) {
            existingBook.setAudioPath(audioPath);
            existingBook.setPdfPath(null);
        }

        // Update tags
        if (tagsString != null && !tagsString.trim().isEmpty()) {
            Set<Tag> tagSet = new HashSet<>();
            String[] tagNames = tagsString.split(",");
            for (String tagName : tagNames) {
                String trimmedName = tagName.trim().toLowerCase();
                if (!trimmedName.isEmpty()) {
                    Tag tag = tagRepository.findByName(trimmedName)
                            .orElseGet(() -> {
                                Tag newTag = new Tag(trimmedName);
                                return tagRepository.save(newTag);
                            });
                    tagSet.add(tag);
                }
            }
            existingBook.setTags(tagSet);
        } else {
            existingBook.setTags(new HashSet<>());
        }

        bookRepository.save(existingBook);
        return "redirect:/";
    }

    @PostMapping("/delete/{id}")
    public String deleteBook(@PathVariable Long id) {
        bookRepository.deleteById(id);
        return "redirect:/";
    }

    @GetMapping("/tags")
    @ResponseBody
    public List<String> getAllTags() {
        return tagRepository.findAll().stream().map(Tag::getName).sorted().toList();
    }
}