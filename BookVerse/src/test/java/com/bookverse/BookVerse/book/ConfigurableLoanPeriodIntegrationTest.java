package com.bookverse.BookVerse.book;

import com.bookverse.BookVerse.AbstractIntegrationTest;
import com.bookverse.BookVerse.history.BookTransactionHistory;
import com.bookverse.BookVerse.history.BookTransactionHistoryRepository;
import com.bookverse.BookVerse.support.TestFixtures;
import com.bookverse.BookVerse.user.User;
import com.bookverse.BookVerse.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that the configured loan period (not the 7-day default) is applied
 * to new borrows when {@code application.borrow.loan-period-days} is overridden.
 */
@SpringBootTest(properties = "application.borrow.loan-period-days=3")
class ConfigurableLoanPeriodIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private BookService bookService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookTransactionHistoryRepository historyRepository;

    private TestFixtures fixtures;

    @BeforeEach
    void setUp() {
        historyRepository.deleteAll();
        bookRepository.deleteAll();
        userRepository.deleteAll();
        fixtures = new TestFixtures(userRepository, bookRepository, historyRepository);
    }

    @AfterEach
    void tearDown() {
        fixtures.clearSecurityContext();
    }

    @Test
    void newBorrow_usesConfiguredLoanPeriod() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);

        LocalDateTime before = LocalDateTime.now();
        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));
        LocalDateTime after = LocalDateTime.now();

        BookTransactionHistory persisted = historyRepository.findById(historyId)
                .orElseThrow(() -> new AssertionError("No borrow history with id " + historyId));
        assertThat(persisted.getDueDate()).isBetween(before.plusDays(3), after.plusDays(3));
    }
}
