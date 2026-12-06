package dev.riverbank.flow;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.riverbank.accounts.repository.AccountRepository;
import dev.riverbank.accounts.service.AccountService;
import dev.riverbank.accounts.repository.EntryRepository;
import dev.riverbank.accounts.repository.HoldRepository;
import dev.riverbank.accounts.service.LedgerService;
import dev.riverbank.accounts.repository.WelcomeGrantRepository;
import dev.riverbank.accounts.mapper.AccountMapper;
import dev.riverbank.accounts.mapper.EntryMapper;
import dev.riverbank.cards.repository.CardRepository;
import dev.riverbank.cards.service.CardService;
import dev.riverbank.cards.repository.PurchaseRepository;
import dev.riverbank.cards.dto.CardSettingsRequest;
import dev.riverbank.cards.dto.PurchaseRequest;
import dev.riverbank.cards.mapper.CardMapper;
import dev.riverbank.deposits.repository.DepositContractRepository;
import dev.riverbank.deposits.service.DepositService;
import dev.riverbank.deposits.dto.DepositApplicationRequest;
import dev.riverbank.deposits.mapper.DepositContractMapper;
import dev.riverbank.loans.repository.LoanContractRepository;
import dev.riverbank.loans.service.LoanService;
import dev.riverbank.loans.dto.LoanApplicationRequest;
import dev.riverbank.loans.mapper.LoanContractMapper;
import dev.riverbank.notifications.repository.NoticeRepository;
import dev.riverbank.notifications.service.NotificationService;
import dev.riverbank.notifications.mapper.NoticeMapper;
import dev.riverbank.payments.repository.PaymentRepository;
import dev.riverbank.payments.service.PaymentService;
import dev.riverbank.payments.dto.TransferRequest;
import dev.riverbank.payments.mapper.PaymentMapper;
import dev.riverbank.platform.Outbox;
import dev.riverbank.platform.RequestKeys;
import dev.riverbank.users.repository.UserProfileRepository;
import dev.riverbank.users.service.UserProfileService;
import dev.riverbank.users.dto.ProfileUpdateRequest;
import dev.riverbank.users.mapper.UserProfileMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BankFlowTest {
    // Separate databases preserve service boundaries. Tests explicitly deliver persisted messages.
    static class Store implements AutoCloseable {
        final JdbcTemplate db;
        final TransactionTemplate tx;
        final Outbox outbox;
        final RequestKeys keys;
        final EntityManagerFactory entityManagerFactory;
        final JpaRepositoryFactory repositories;

        Store(String service) throws Exception {
            String url = "jdbc:h2:mem:" + UUID.randomUUID()
                    + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";
            var dataSource = new DriverManagerDataSource(url, "sa", "");
            db = new JdbcTemplate(dataSource);
            for (String file : List.of("platform/src/main/resources/platform.sql",
                    service + "/src/main/resources/domain.sql")) {
                String sql = Files.readString(Path.of("..", file))
                        .replace("timestamptz", "timestamp with time zone")
                        .replace(" WHERE published_at IS NULL;", ";");
                for (String statement : sql.split(";")) if (!statement.isBlank()) db.execute(statement);
            }

            var entityManagerFactoryBean = new LocalContainerEntityManagerFactoryBean();
            entityManagerFactoryBean.setDataSource(dataSource);
            entityManagerFactoryBean.setPackagesToScan("dev.riverbank." + service);
            entityManagerFactoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            var properties = new Properties();
            properties.setProperty("hibernate.hbm2ddl.auto", "none");
            entityManagerFactoryBean.setJpaProperties(properties);
            entityManagerFactoryBean.afterPropertiesSet();
            entityManagerFactory = entityManagerFactoryBean.getObject();

            var transactionManager = new JpaTransactionManager(entityManagerFactory);
            transactionManager.setDataSource(dataSource);
            tx = new TransactionTemplate(transactionManager);

            EntityManager sharedEntityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
            repositories = new JpaRepositoryFactory(sharedEntityManager);
            outbox = new Outbox(db, new ObjectMapper());
            keys = new RequestKeys(db);
        }

        <R> R repository(Class<R> type) {
            return repositories.getRepository(type);
        }

        <T> T in(Supplier<T> worker) {
            return tx.execute(status -> worker.get());
        }

        void run(Runnable worker) {
            tx.executeWithoutResult(status -> worker.run());
        }

        String message(UUID id) {
            return db.queryForObject("SELECT payload FROM outbox WHERE message_key=?", String.class, id);
        }

        int count(String table) {
            return db.queryForObject("SELECT count(*) FROM " + table, Integer.class);
        }

        @Override
        public void close() {
            entityManagerFactory.close();
        }
    }

    Store accounts, payments, deposits, notifications, loans, cards;
    LedgerService ledger;
    AccountService accountService;
    PaymentService paymentService;
    DepositService depositService;
    NotificationService notificationService;
    LoanService loanService;
    CardService cardService;
    UUID anna, boris;

    @BeforeEach
    void openAccounts() throws Exception {
        accounts = new Store("accounts");
        payments = new Store("payments");
        deposits = new Store("deposits");
        notifications = new Store("notifications");
        loans = new Store("loans");
        cards = new Store("cards");

        ledger = new LedgerService(accounts.db, accounts.outbox,
                accounts.repository(AccountRepository.class),
                accounts.repository(EntryRepository.class),
                accounts.repository(HoldRepository.class));
        accountService = new AccountService(
                accounts.repository(AccountRepository.class),
                accounts.repository(EntryRepository.class),
                accounts.repository(WelcomeGrantRepository.class),
                ledger, accounts.keys,
                Mappers.getMapper(AccountMapper.class),
                Mappers.getMapper(EntryMapper.class));
        paymentService = new PaymentService(
                payments.repository(PaymentRepository.class), payments.keys, payments.outbox,
                Mappers.getMapper(PaymentMapper.class));
        depositService = new DepositService(
                deposits.repository(DepositContractRepository.class), deposits.keys, deposits.outbox,
                deposits.db, Mappers.getMapper(DepositContractMapper.class));
        loanService = new LoanService(
                loans.repository(LoanContractRepository.class), loans.keys, loans.outbox,
                loans.db, Mappers.getMapper(LoanContractMapper.class));
        notificationService = new NotificationService(
                notifications.repository(NoticeRepository.class),
                Mappers.getMapper(NoticeMapper.class), new ObjectMapper());
        cardService = new CardService(
                cards.repository(CardRepository.class), cards.repository(PurchaseRepository.class),
                cards.keys, cards.outbox, bearer -> List.of(), Mappers.getMapper(CardMapper.class));

        anna = accounts.in(() -> accountService.open("anna", UUID.randomUUID()));
        boris = accounts.in(() -> accountService.open("boris", UUID.randomUUID()));
    }

    @AfterEach
    void closeStores() {
        for (Store store : List.of(accounts, payments, deposits, notifications, loans, cards)) {
            if (store != null) store.close();
        }
    }

    UUID pay(UUID key, long amount) {
        return payments.in(() -> paymentService.transfer("anna", key, new TransferRequest(anna, boris, amount)));
    }

    String deliver(Store sender, UUID operation) {
        String payload = sender.message(operation);
        accounts.run(() -> ledger.receive(payload));
        return accounts.message(operation);
    }

    long available(UUID id) {
        return accounts.db.queryForObject("SELECT balance-reserved FROM accounts WHERE id=?", Long.class, id);
    }

    @Test
    void repeatedRequestAndRedeliveryHaveOneFinancialEffect() {
        var key = UUID.randomUUID();
        var id = pay(key, 50000);
        assertEquals(id, pay(key, 50000));
        assertThrows(ResponseStatusException.class, () -> pay(key, 51000));
        assertEquals(1, payments.count("outbox"));
        String result = deliver(payments, id);
        assertEquals(result, deliver(payments, id));
        for (int i = 0; i < 2; i++) {
            payments.run(() -> paymentService.finish(result));
            notifications.run(() -> notificationService.receive(result));
        }
        assertEquals(950000, available(anna));
        assertEquals(1050000, available(boris));
        assertEquals(1, notifications.count("notices"));
        assertEquals("COMPLETED", paymentService.list("anna").getFirst().status());
        assertEquals(950000, accountService.list("anna").getFirst().available());
        assertEquals(0L, accounts.db.queryForObject("SELECT sum(delta) FROM entries WHERE operation=?", Long.class, id));
        assertEquals(-50000, accountService.entries("anna", anna).getFirst().delta());
    }

    @Test
    void profileKeepsTrimmedValuesAndFallsBackToTokenName() throws Exception {
        try (var users = new Store("users")) {
            var service = new UserProfileService(users.repository(UserProfileRepository.class),
                    Mappers.getMapper(UserProfileMapper.class));
            assertEquals("anna", service.me("anna", "anna").displayName());
            users.in(() -> {
                service.edit("anna", new ProfileUpdateRequest("  Анна  ", " anna@example.com "));
                return null;
            });
            var saved = service.me("anna", "anna");
            assertEquals("Анна", saved.displayName());
            assertEquals("anna@example.com", saved.contact());
        }
    }

    @Test
    void transactionRollbackRemovesBusinessWriteAndOutgoingMessage() {
        assertThrows(IllegalStateException.class, () -> payments.run(() -> {
            paymentService.transfer("anna", UUID.randomUUID(), new TransferRequest(anna, boris, 500));
            throw new IllegalStateException("simulated crash before commit");
        }));
        assertEquals(0, payments.count("payments"));
        assertEquals(0, payments.count("outbox"));
        assertEquals(0, payments.count("request_keys"));
    }

    @Test
    void concurrentSpendsCannotOverdraw() throws Exception {
        var first = pay(UUID.randomUUID(), 700000);
        var second = pay(UUID.randomUUID(), 700000);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> accounts.outbox.decode(deliver(payments, first)).status());
            var b = pool.submit(() -> accounts.outbox.decode(deliver(payments, second)).status());
            assertEquals(Set.of("COMPLETED", "INSUFFICIENT_FUNDS"), Set.of(a.get(), b.get()));
        }
        assertEquals(300000, available(anna));
    }

    @Test
    void anotherCustomersAccountCannotBeDebited() {
        var id = payments.in(() -> paymentService.transfer("boris", UUID.randomUUID(),
                new TransferRequest(anna, boris, 90000)));
        assertEquals("INVALID_ACCOUNT", accounts.outbox.decode(deliver(payments, id)).status());
        assertEquals(1000000, available(anna));
    }

    @Test
    void cancellationReleasesExactlyOneReservation() {
        var id = deposits.in(() -> depositService.open("anna", UUID.randomUUID(),
                new DepositApplicationRequest(anna, 200000)));
        var reserved = deliver(deposits, id);
        assertEquals(800000, available(anna));
        deposits.run(() -> depositService.cancel("anna", id));
        deposits.run(() -> depositService.finish(reserved));
        deposits.run(() -> depositService.finish(reserved));
        var release = deposits.db.queryForObject("SELECT message_key FROM outbox WHERE message_key<>?", UUID.class, id);
        assertNotNull(release);
        deposits.run(() -> depositService.finish(deliver(deposits, release)));
        assertEquals("CANCELLED", depositService.list("anna").getFirst().status());
        assertEquals(1000000, available(anna));
        assertEquals(0, accounts.count("holds"));
    }

    @Test
    void activeDepositCanBeClosedEarly() {
        var id = deposits.in(() -> depositService.open("anna", UUID.randomUUID(),
                new DepositApplicationRequest(anna, 200000)));
        deposits.run(() -> depositService.finish(deliver(deposits, id)));
        var capture = deposits.db.queryForObject("SELECT message_key FROM outbox WHERE message_key<>?", UUID.class, id);
        assertNotNull(capture);
        deposits.run(() -> depositService.finish(deliver(deposits, capture)));
        assertEquals(800000, available(anna));
        var close = deposits.in(() -> depositService.close("anna", id, UUID.randomUUID()));
        deposits.run(() -> depositService.finish(deliver(deposits, close)));
        assertEquals("CLOSED", depositService.list("anna").getFirst().status());
        assertEquals(1000000, available(anna));
    }

    @Test
    void blockedCardAndPerPurchaseLimitAreEnforcedBeforePosting() {
        var card = UUID.randomUUID();
        cards.db.update("INSERT INTO cards(id,owner_id,account,last_four,purchase_limit) VALUES(?,?,?,?,?)",
                card, "anna", anna, "1234", 10000);
        assertThrows(ResponseStatusException.class, () -> cards.in(() ->
                cardService.purchase("anna", card, UUID.randomUUID(), new PurchaseRequest(10001))));
        cards.run(() -> cardService.settings("anna", card, new CardSettingsRequest(true, 10000)));
        assertThrows(ResponseStatusException.class, () -> cards.in(() ->
                cardService.purchase("anna", card, UUID.randomUUID(), new PurchaseRequest(900))));
        assertEquals(0, cards.count("outbox"));
        cards.run(() -> cardService.settings("anna", card, new CardSettingsRequest(false, 10000)));
        var operation = cards.in(() -> cardService.purchase("anna", card, UUID.randomUUID(), new PurchaseRequest(900)));
        cards.run(() -> cardService.finish(deliver(cards, operation)));
        assertEquals(999100, available(anna));
        assertEquals("COMPLETED", cards.db.queryForObject("SELECT status FROM purchases WHERE id=?",
                String.class, operation));
    }

    @Test
    void loanRepaymentIncludesAgreedInterest() {
        var id = loans.in(() -> loanService.open("anna", UUID.randomUUID(),
                new LoanApplicationRequest(anna, 100000)));
        loans.run(() -> loanService.finish(deliver(loans, id)));
        assertEquals(1100000, available(anna));
        var repay = loans.in(() -> loanService.close("anna", id, UUID.randomUUID()));
        loans.run(() -> loanService.finish(deliver(loans, repay)));
        assertEquals("CLOSED", loanService.list("anna").getFirst().status());
        assertEquals(998027, available(anna));
    }
}
