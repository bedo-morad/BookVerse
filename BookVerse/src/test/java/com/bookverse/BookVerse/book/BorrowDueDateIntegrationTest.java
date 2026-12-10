package com.bookverse.BookVerse.book;

import com.bookverse.BookVerse.AbstractIntegrationTest;
import com.bookverse.BookVerse.common.PageResponse;
import com.bookverse.BookVerse.history.BookTransactionHistory;
import com.bookverse.BookVerse.history.BookTransactionHistoryRepository;
import com.bookverse.BookVerse.support.TestFixtures;
import com.bookverse.BookVerse.user.User;
import com.bookverse.BookVerse.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class BorrowDueDateIntegrationTest extends AbstractIntegrationTest {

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
    void newBorrow_hasDueDateSevenDaysAfterBorrow_andIsNotOverdue() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);

        LocalDateTime before = LocalDateTime.now();
        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));
        LocalDateTime after = LocalDateTime.now();

        BookTransactionHistory persisted = persistedHistory(historyId);
        assertThat(persisted.getDueDate())
                .isBetween(before.plusDays(7), after.plusDays(7));

        BorrowedBooksResponse response = onlyBorrowedBook(borrower);
        assertThat(response.getDueDate()).isBetween(before.plusDays(7), after.plusDays(7));
        assertThat(response.isOverdue()).isFalse();
    }

    @Test
    void borrowPastDueDateAndNotReturned_reportsOverdue() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);

        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));
        moveDueDateIntoPast(historyId, borrower);

        BorrowedBooksResponse response = onlyBorrowedBook(borrower);
        assertThat(response.isReturned()).isFalse();
        assertThat(response.getDueDate()).isBefore(LocalDateTime.now());
        assertThat(response.isOverdue()).isTrue();
    }

    @Test
    void returnedBorrowPastDueDate_reportsNotOverdue() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);

        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));
        moveDueDateIntoPast(historyId, borrower);
        bookService.returnBook(book.getId(), fixtures.authenticateAs(borrower));

        BorrowedBooksResponse response = onlyBorrowedBook(borrower);
        assertThat(response.isReturned()).isTrue();
        assertThat(response.isOverdue()).isFalse();
    }

    @Test
    void ownerLentOutBooks_returnsOverdueLentOutBookOnly() {
        User owner = fixtures.createUser("owner");
        User otherOwner = fixtures.createUser("otherowner");
        User borrower = fixtures.createUser("borrower");
        Book overdueBook = fixtures.createBook(owner);
        Book returnedBook = fixtures.createBook(owner);
        Book notOverdueBook = fixtures.createBook(owner);
        Book othersBook = fixtures.createBook(otherOwner);

        Integer overdueHistoryId = bookService.borrowBook(overdueBook.getId(), fixtures.authenticateAs(borrower));
        moveDueDateIntoPast(overdueHistoryId, borrower);
        Integer returnedHistoryId = bookService.borrowBook(returnedBook.getId(), fixtures.authenticateAs(borrower));
        moveDueDateIntoPast(returnedHistoryId, borrower);
        bookService.returnBook(returnedBook.getId(), fixtures.authenticateAs(borrower));
        bookService.borrowBook(notOverdueBook.getId(), fixtures.authenticateAs(borrower));
        Integer othersHistoryId = bookService.borrowBook(othersBook.getId(), fixtures.authenticateAs(borrower));
        moveDueDateIntoPast(othersHistoryId, borrower);

        PageResponse<BorrowedBooksResponse> lentOut =
                bookService.findAllLentOutBooks(0, 10, fixtures.authenticateAs(owner));

        assertThat(lentOut.getContent()).hasSize(2);
        BorrowedBooksResponse overdue = lentOut.getContent().stream()
                .filter(b -> overdueBook.getId().equals(b.getId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("overdue book missing from owner's lent-out list"));
        assertThat(overdue.isOverdue()).isTrue();
        assertThat(overdue.isReturned()).isFalse();
        assertThat(overdue.getDueDate()).isBefore(LocalDateTime.now());

        BorrowedBooksResponse notOverdue = lentOut.getContent().stream()
                .filter(b -> notOverdueBook.getId().equals(b.getId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("not-overdue book missing from owner's lent-out list"));
        assertThat(notOverdue.isOverdue()).isFalse();

        assertThat(lentOut.getContent()).extracting(BorrowedBooksResponse::getId)
                .doesNotContain(returnedBook.getId(), othersBook.getId());
    }

    private BorrowedBooksResponse onlyBorrowedBook(User borrower) {
        PageResponse<BorrowedBooksResponse> borrowed =
                bookService.findAllBorrowedBooks(0, 10, fixtures.authenticateAs(borrower));
        assertThat(borrowed.getContent()).hasSize(1);
        return borrowed.getContent().get(0);
    }

    private void moveDueDateIntoPast(Integer historyId, User actor) {
        BookTransactionHistory history = persistedHistory(historyId);
        history.setDueDate(LocalDateTime.now().minusDays(1));
        fixtures.authenticateAs(actor);
        historyRepository.save(history);
    }

    private BookTransactionHistory persistedHistory(Integer historyId) {
        return historyRepository.findById(historyId)
                .orElseThrow(() -> new AssertionError("No borrow history with id " + historyId));
    }
}
