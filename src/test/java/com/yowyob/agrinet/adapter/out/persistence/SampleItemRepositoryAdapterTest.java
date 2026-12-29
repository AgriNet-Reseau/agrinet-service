package com.yowyob.agrinet.adapter.out.persistence;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import reactor.test.StepVerifier;
import com.yowyob.agrinet.domain.model.SampleItem;

/**
 * Vérifie que l'adaptateur écrit réellement en base : migrations Liquibase appliquées sur un
 * PostgreSQL jetable, puis lecture de la ligne. Sans Docker, la classe est ignorée.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class SampleItemRepositoryAdapterTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        String hostPort = POSTGRES.getHost() + ":" + POSTGRES.getFirstMappedPort() + "/" + POSTGRES.getDatabaseName();
        registry.add("spring.r2dbc.url", () -> "r2dbc:postgresql://" + hostPort);
        registry.add("spring.r2dbc.username", POSTGRES::getUsername);
        registry.add("spring.r2dbc.password", POSTGRES::getPassword);
        registry.add("spring.liquibase.url", POSTGRES::getJdbcUrl);
        registry.add("spring.liquibase.user", POSTGRES::getUsername);
        registry.add("spring.liquibase.password", POSTGRES::getPassword);
    }

    @Autowired
    SampleItemRepositoryAdapter adapter;

    @Autowired
    DatabaseClient databaseClient;

    @Test
    void saveEcritLaLigneEnBase() {
        UUID tenant = UUID.randomUUID();
        SampleItem item = SampleItem.create(tenant, "parcelle nord");

        StepVerifier.create(adapter.save(item))
            .expectNextMatches(saved -> saved.id().equals(item.id()))
            .verifyComplete();

        StepVerifier.create(databaseClient.sql("select count(*) from sample_items where id = :id")
                .bind("id", item.id())
                .map(row -> row.get(0, Long.class))
                .one())
            .expectNext(1L)
            .verifyComplete();
    }

    @Test
    void findByTenantIdNeRendQueLesElementsDuTenant() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();

        StepVerifier.create(adapter.save(SampleItem.create(tenantA, "a1"))
                .then(adapter.save(SampleItem.create(tenantA, "a2")))
                .then(adapter.save(SampleItem.create(tenantB, "b1")))
                .thenMany(adapter.findByTenantId(tenantA)))
            .expectNextCount(2)
            .verifyComplete();
    }
}
