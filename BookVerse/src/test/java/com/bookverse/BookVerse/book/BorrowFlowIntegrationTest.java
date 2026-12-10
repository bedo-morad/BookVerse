package com.bookverse.BookVerse.book;

import com.bookverse.BookVerse.AbstractIntegrationTest;
import com.bookverse.BookVerse.exception.OperationNotPermittedException;
import com.bookverse.BookVerse.history.BookTransactionHistory;
import com.bookverse.BookVerse.history.BookTransactionHistoryRepository;
import com.bookverse.BookVerse.support.TestFixtures;
import com.bookverse.BookVerse.user.User;
import com.bookverse.BookVerse.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BorrowFlowIntegrationTest extends AbstractIntegrationTest {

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
    void borrowThenReturnThenApproveReturn_persistsEachStep() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);

        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));

        BookTransactionHistory afterBorrow = persistedHistory(historyId);
        assertThat(afterBorrow.getBook().getId()).isEqualTo(book.getId());
        assertThat(afterBorrow.getUser().getId()).isEqualTo(borrower.getId());
        assertThat(afterBorrow.isReturned()).isFalse();
        assertThat(afterBorrow.isReturnApproved()).isFalse();

        Integer returnedHistoryId = bookService.returnBook(book.getId(), fixtures.authenticateAs(borrower));

        assertThat(returnedHistoryId).isEqualTo(historyId);
        BookTransactionHistory afterReturn = persistedHistory(historyId);
        assertThat(afterReturn.isReturned()).isTrue();
        assertThat(afterReturn.isReturnApproved()).isFalse();

        Integer approvedHistoryId =
                bookService.approveReturnBorrowBook(book.getId(), fixtures.authenticateAs(owner));

        assertThat(approvedHistoryId).isEqualTo(historyId);
        BookTransactionHistory afterApproval = persistedHistory(historyId);
        assertThat(afterApproval.isReturned()).isTrue();
        assertThat(afterApproval.isReturnApproved()).isTrue();
    }

    @Test
    void borrowingOwnBook_isRejected() {
        User owner = fixtures.createUser("owner");
        Book book = fixtures.createBook(owner);

        assertThatThrownBy(() -> bookService.borrowBook(book.getId(), fixtures.authenticateAs(owner)))
                .isInstanceOf(OperationNotPermittedException.class)
                .hasMessageContaining("can not borrow your own book");

        assertThat(historyRepository.count()).isZero();
    }

    @Test
    void borrowingArchivedBook_isRejected() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner, true, true);

        assertThatThrownBy(() -> bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower)))
                .isInstanceOf(OperationNotPermittedException.class)
                .hasMessageContaining("archived or not shareable");

        assertThat(historyRepository.count()).isZero();
    }

    @Test
    void borrowingNonShareableBook_isRejected() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner, false, false);

        assertThatThrownBy(() -> bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower)))
                .isInstanceOf(OperationNotPermittedException.class)
                .hasMessageContaining("archived or not shareable");

        assertThat(historyRepository.count()).isZero();
    }

    @Test
    void borrowingAlreadyBorrowedBook_isRejected() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);

        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));

        assertThatThrownBy(() -> bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower)))
                .isInstanceOf(OperationNotPermittedException.class)
                .hasMessageContaining("already borrowed");

        assertThat(historyRepository.count()).isEqualTo(1);
        BookTransactionHistory history = persistedHistory(historyId);
        assertThat(history.isReturned()).isFalse();
        assertThat(history.isReturnApproved()).isFalse();
    }

    @Test
    void returningBookBorrowedBySomeoneElse_isRejected() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        User thirdUser = fixtures.createUser("third");
        Book book = fixtures.createBook(owner);

        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));

        assertThatThrownBy(() -> bookService.returnBook(book.getId(), fixtures.authenticateAs(thirdUser)))
                .isInstanceOf(OperationNotPermittedException.class)
                .hasMessageContaining("You did not borrow this book");

        assertThat(persistedHistory(historyId).isReturned()).isFalse();
    }

    @Test
    void approvingReturnByNonOwner_isRejected() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);

        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));
        bookService.returnBook(book.getId(), fixtures.authenticateAs(borrower));

        assertThatThrownBy(() -> bookService.approveReturnBorrowBook(book.getId(), fixtures.authenticateAs(borrower)))
                .isInstanceOf(OperationNotPermittedException.class)
                .hasMessageContaining("return book you don't own");

        BookTransactionHistory history = persistedHistory(historyId);
        assertThat(history.isReturned()).isTrue();
        assertThat(history.isReturnApproved()).isFalse();
    }

    @Test
    void approvingReturnBeforeBookIsReturned_isRejected() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);
        BookTransactionHistory borrow = fixtures.createBorrow(book, borrower);

        assertThatThrownBy(() -> bookService.approveReturnBorrowBook(book.getId(), fixtures.authenticateAs(owner)))
                .isInstanceOf(OperationNotPermittedException.class)
                .hasMessageContaining("not returned yet");

        BookTransactionHistory history = persistedHistory(borrow.getId());
        assertThat(history.isReturned()).isFalse();
        assertThat(history.isReturnApproved()).isFalse();
    }

    private BookTransactionHistory persistedHistory(Integer historyId) {
        return historyRepository.findById(historyId)
                .orElseThrow(() -> new AssertionError("No borrow history with id " + historyId));
    }
}
