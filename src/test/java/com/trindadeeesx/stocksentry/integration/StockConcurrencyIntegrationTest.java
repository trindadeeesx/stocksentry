package com.trindadeeesx.stocksentry.integration;

import com.trindadeeesx.stocksentry.application.stock.StockService;
import com.trindadeeesx.stocksentry.domain.product.Product;
import com.trindadeeesx.stocksentry.domain.product.UnitType;
import com.trindadeeesx.stocksentry.domain.stock.MovementType;
import com.trindadeeesx.stocksentry.domain.tenant.Tenant;
import com.trindadeeesx.stocksentry.domain.user.User;
import com.trindadeeesx.stocksentry.domain.user.UserRole;
import com.trindadeeesx.stocksentry.infraestructure.persistence.ProductRepository;
import com.trindadeeesx.stocksentry.infraestructure.persistence.StockMovementRepository;
import com.trindadeeesx.stocksentry.infraestructure.persistence.TenantRepository;
import com.trindadeeesx.stocksentry.infraestructure.persistence.UserRepository;
import com.trindadeeesx.stocksentry.support.IntegrationTest;
import com.trindadeeesx.stocksentry.web.dto.stock.MovementRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prova que o lock pessimista (SELECT ... FOR UPDATE) serializa movimentações
 * simultâneas do mesmo produto: sem ele, duas saídas leriam o mesmo saldo e o
 * estoque ficaria negativo ou perderia atualizações.
 */
@IntegrationTest
class StockConcurrencyIntegrationTest {

    @Autowired StockService stockService;
    @Autowired TenantRepository tenantRepository;
    @Autowired UserRepository userRepository;
    @Autowired ProductRepository productRepository;
    @Autowired StockMovementRepository movementRepository;

    private User operator;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Tenant tenant = tenantRepository.save(Tenant.builder()
                .name("Loja " + suffix)
                .slug("loja-" + suffix)
                .active(true)
                .build());
        operator = userRepository.save(User.builder()
                .tenant(tenant)
                .name("Operador")
                .email("operador-" + suffix + "@example.com")
                .passwordHash("{noop}unused")
                .role(UserRole.OPERATOR)
                .active(true)
                .build());
    }

    @Test
    void simultaneousExitsNeverOversellTheLastUnit() throws Exception {
        Product product = newProduct(BigDecimal.ONE);

        List<Outcome> outcomes = runConcurrently(2, () -> stockService.registerMovement(
                product.getId(), movement(MovementType.EXIT, BigDecimal.ONE)));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(outcomes).filteredOn(o -> !o.succeeded())
                .singleElement()
                .extracting(Outcome::error)
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(currentStock(product)).isEqualByComparingTo("0");
        assertThat(movementRepository.findAllByProductIdOrderByCreatedAtDesc(product.getId(), Pageable.unpaged()))
                .hasSize(1);
    }

    @Test
    void simultaneousEntriesAreNeverLost() throws Exception {
        Product product = newProduct(BigDecimal.ZERO);
        int threads = 10;

        List<Outcome> outcomes = runConcurrently(threads, () -> stockService.registerMovement(
                product.getId(), movement(MovementType.ENTRY, BigDecimal.ONE)));

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(currentStock(product)).isEqualByComparingTo(String.valueOf(threads));
    }

    private Product newProduct(BigDecimal stock) {
        return productRepository.save(Product.builder()
                .tenant(operator.getTenant())
                .name("Café em grãos 1 kg")
                .sku("CAFE-" + UUID.randomUUID().toString().substring(0, 6))
                .unit(UnitType.UN)
                .currentStock(stock)
                .minStock(BigDecimal.ZERO)
                .active(true)
                .build());
    }

    private BigDecimal currentStock(Product product) {
        return productRepository.findById(product.getId()).orElseThrow().getCurrentStock();
    }

    private static MovementRequest movement(MovementType type, BigDecimal quantity) {
        MovementRequest request = new MovementRequest();
        request.setType(type);
        request.setQuantity(quantity);
        request.setReason("teste de concorrência");
        return request;
    }

    /** Solta todas as threads ao mesmo tempo, cada uma autenticada como o operador. */
    private List<Outcome> runConcurrently(int threads, Callable<?> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(operator, null, operator.getAuthorities()));
                    ready.countDown();
                    start.await();
                    try {
                        action.call();
                        return new Outcome(null);
                    } catch (Exception e) {
                        return new Outcome(e);
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }));
            }
            ready.await(10, TimeUnit.SECONDS);
            start.countDown();
            List<Outcome> outcomes = new ArrayList<>();
            for (Future<Outcome> future : futures) {
                outcomes.add(future.get(30, TimeUnit.SECONDS));
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }

    private record Outcome(Exception error) {
        boolean succeeded() {
            return error == null;
        }
    }
}
