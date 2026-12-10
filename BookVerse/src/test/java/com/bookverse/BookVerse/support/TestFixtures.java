package com.bookverse.BookVerse.support;

import com.bookverse.BookVerse.book.Book;
import com.bookverse.BookVerse.book.BookRepository;
import com.bookverse.BookVerse.history.BookTransactionHistory;
import com.bookverse.BookVerse.history.BookTransactionHistoryRepository;
import com.bookverse.BookVerse.user.User;
import com.bookverse.BookVerse.user.UserRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Builders for users, books and borrows in known states.
 * <p>
 * The production code reads the current user both from the {@link Authentication}
 * passed to {@code BookService} and from the {@code SecurityContextHolder} (JPA
 * auditing needs it — {@code createdBy} is non-nullable), so {@link #authenticateAs}
 * sets up both.
 */
public class TestFixtures {

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final BookTransactionHistoryRepository historyRepository;

    public TestFixtures(UserRepository userRepository,
                        BookRepository bookRepository,
                        BookTransactionHistoryRepository historyRepository) {
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.historyRepository = historyRepository;
    }

    public User createUser() {
        return createUser("user");
    }

    public User createUser(String label) {
        User user = User.builder()
                .firstname(label)
                .lastname("Test")
                .email(label + "-" + UUID.randomUUID() + "@test.local")
                .password("password")
                .accountLocked(false)
                .enabled(true)
                .roles(new ArrayList<>())
                .build();
        return userRepository.save(user);
    }

    public Book createBook(User owner) {
        return createBook(owner, false, true);
    }

    public Book createBook(User owner, boolean archived, boolean sharable) {
        Book book = Book.builder()
                .title("Test book")
                .authorName("Test author")
                .isbn(UUID.randomUUID().toString())
                .synopsis("A book created by tests")
                .archived(archived)
                .sharable(sharable)
                .owner(owner)
                .build();
        authenticateAs(owner);
        return bookRepository.save(book);
    }

    /** Seeds a borrow in the default state: not returned, return not approved, due in 7 days. */
    public BookTransactionHistory createBorrow(Book book, User borrower) {
        return createBorrow(book, borrower, LocalDateTime.now().plusDays(7));
    }

    public BookTransactionHistory createBorrow(Book book, User borrower, LocalDateTime dueDate) {
        BookTransactionHistory history = BookTransactionHistory.builder()
                .book(book)
                .user(borrower)
                .returned(false)
                .returnApproved(false)
                .dueDate(dueDate)
                .build();
        authenticateAs(borrower);
        return historyRepository.save(history);
    }

    public Authentication authenticateAs(User user) {
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(user, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return authentication;
    }

    public void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
}
