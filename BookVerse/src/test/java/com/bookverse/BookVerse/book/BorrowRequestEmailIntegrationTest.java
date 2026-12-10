package com.bookverse.BookVerse.book;

import com.bookverse.BookVerse.AbstractIntegrationTest;
import com.bookverse.BookVerse.exception.OperationNotPermittedException;
import com.bookverse.BookVerse.history.BookTransactionHistoryRepository;
import com.bookverse.BookVerse.support.CapturingJavaMailSender;
import com.bookverse.BookVerse.support.TestFixtures;
import com.bookverse.BookVerse.user.User;
import com.bookverse.BookVerse.user.UserRepository;
import jakarta.mail.Message;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static com.bookverse.BookVerse.support.CapturingJavaMailSender.contentOf;

class BorrowRequestEmailIntegrationTest extends AbstractIntegrationTest {

    @TestConfiguration
    static class MailTestConfig {
        @Bean
        @Primary
        CapturingJavaMailSender capturingJavaMailSender() {
            return new CapturingJavaMailSender();
        }
    }

    @Autowired
    private BookService bookService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookTransactionHistoryRepository historyRepository;

    @Autowired
    private CapturingJavaMailSender mailSender;

    private TestFixtures fixtures;

    @BeforeEach
    void setUp() {
        historyRepository.deleteAll();
        bookRepository.deleteAll();
        userRepository.deleteAll();
        mailSender.reset();
        fixtures = new TestFixtures(userRepository, bookRepository, historyRepository);
    }

    @AfterEach
    void tearDown() {
        fixtures.clearSecurityContext();
        mailSender.reset();
    }

    @Test
    void successfulBorrow_sendsOneEmailToOwnerIdentifyingBookAndBorrower() throws Exception {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = createBookWithTitle(owner, "The Borrowed Title");

        bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));

        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(mailSender.getSentMessages()).hasSize(1));

        MimeMessage email = mailSender.getSentMessages().get(0);
        assertThat(email.getRecipients(Message.RecipientType.TO))
                .containsExactly(new InternetAddress(owner.getEmail()));
        String body = contentOf(email);
        assertThat(body)
                .contains("The Borrowed Title")
                .contains(borrower.getFullName())
                .contains(borrower.getEmail());
    }

    @Test
    void borrowingOwnBook_sendsNoEmail() {
        User owner = fixtures.createUser("owner");
        Book book = fixtures.createBook(owner);

        try {
            bookService.borrowBook(book.getId(), fixtures.authenticateAs(owner));
        } catch (OperationNotPermittedException expected) {
            // rejected borrow must not notify
        }

        assertNoEmailSent();
    }

    @Test
    void borrowingNonShareableBook_sendsNoEmail() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner, false, false);

        try {
            bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));
        } catch (OperationNotPermittedException expected) {
            // rejected borrow must not notify
        }

        assertNoEmailSent();
    }

    @Test
    void borrowingAlreadyBorrowedBook_sendsNoSecondEmail() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);
        // Seed an existing borrow directly so no notification has been sent yet.
        fixtures.createBorrow(book, borrower);

        try {
            bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));
        } catch (OperationNotPermittedException expected) {
            // rejected borrow must not notify
        }

        assertNoEmailSent();
    }

    @Test
    void returnAndApproveReturn_sendNoEmail() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);
        // Seed the borrow directly so only return/approval are exercised here.
        fixtures.createBorrow(book, borrower);

        bookService.returnBook(book.getId(), fixtures.authenticateAs(borrower));
        bookService.approveReturnBorrowBook(book.getId(), fixtures.authenticateAs(owner));

        assertNoEmailSent();
    }

    @Test
    void mailFailure_borrowStillSucceedsAndPersists() {
        User owner = fixtures.createUser("owner");
        User borrower = fixtures.createUser("borrower");
        Book book = fixtures.createBook(owner);
        mailSender.setFailOnSend(true);

        Integer historyId = bookService.borrowBook(book.getId(), fixtures.authenticateAs(borrower));

        assertThat(historyId).isNotNull();
        assertThat(historyRepository.findById(historyId)).isPresent();
        // The (async) send was attempted but its failure did not surface.
        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(mailSender.getSendAttempts()).isEqualTo(1));
        assertThat(mailSender.getSentMessages()).isEmpty();
    }

    private Book createBookWithTitle(User owner, String title) {
        Book book = fixtures.createBook(owner);
        book.setTitle(title);
        fixtures.authenticateAs(owner);
        return bookRepository.save(book);
    }

    private void assertNoEmailSent() {
        // Give any (incorrectly) submitted async task a bounded window to land,
        // then assert nothing arrived.
        await().during(Duration.ofMillis(750))
                .untilAsserted(() -> assertThat(mailSender.getSendAttempts()).isZero());
        assertThat(mailSender.getSentMessages()).isEmpty();
    }
}
