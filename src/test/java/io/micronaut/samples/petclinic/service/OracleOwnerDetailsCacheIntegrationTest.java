package io.micronaut.samples.petclinic.service;

import io.micronaut.cache.CacheManager;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.env.Environment;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.jdbc.DataSourceResolver;
import io.micronaut.runtime.server.EmbeddedServer;
import io.micronaut.samples.petclinic.model.Owner;
import io.micronaut.samples.petclinic.model.Pet;
import io.micronaut.samples.petclinic.model.PetType;
import io.micronaut.samples.petclinic.model.Visit;
import io.micronaut.samples.petclinic.oracle.model.OwnerCareView;
import io.micronaut.samples.petclinic.repository.PetTypeRepository;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Oracle integration coverage for owner-detail cache keys, serialization, and persistence.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@MicronautTest(transactional = false)
@Requires(env = "oracle")
@Property(name = "petclinic.sample-data.enabled", value = "false")
class OracleOwnerDetailsCacheIntegrationTest {

    private static final String CACHE_NAME = "owner-details";
    private static final Duration WAIT_TIMEOUT = Duration.ofSeconds(30);

    @Inject
    ClinicService clinicService;

    @Inject
    PetTypeRepository petTypeRepository;

    @Inject
    Environment environment;

    @Inject
    DataSource dataSource;

    @Inject
    DataSourceResolver dataSourceResolver;

    @Inject
    CacheManager<?> cacheManager;

    @Inject
    OwnerCareViewService ownerCareViewService;

    @Inject
    @Client("/")
    HttpClient client;

    @AfterEach
    void clearTestCache() {
        cacheManager.getCache(CACHE_NAME).invalidateAll();
    }

    @Test
    void ownerCareDocumentUpdatesInvalidateCachedOwnerDetails() throws Exception {
        Owner owner = clinicService.saveOwner(new Owner(
                "Document", "CacheInvalidation", "Original address", "Madison", "1234567890"), null);
        try {
            clinicService.findOwnerById(owner.id());
            assertThat(cacheManager.getCache(CACHE_NAME).get(owner.id(), Owner.class)).contains(owner);

            OwnerCareView document = ownerCareViewService.findById(owner.id());
            OwnerCareView updated = new OwnerCareView(document.id(), document.firstName(), document.lastName(),
                    document.address(), "Updated city", document.telephone(), document.pets(), document.metadata());
            var response = client.toBlocking().exchange(HttpRequest.PUT(
                    "/owners/" + owner.id() + "/care-record", updated)
                    .contentType(MediaType.APPLICATION_JSON_TYPE), OwnerCareView.class);
            assertThat(response.code()).isEqualTo(200);

            assertThat(cacheManager.getCache(CACHE_NAME).get(owner.id(), Owner.class)).isEmpty();
            Owner refreshed = clinicService.findOwnerById(owner.id());
            assertThat(refreshed.city()).isEqualTo("Updated city");
            assertThat(cacheManager.getCache(CACHE_NAME).get(owner.id(), Owner.class)).contains(refreshed);
        } finally {
            clinicService.deleteOwner(owner);
        }
    }

    @Test
    void ownerDetailsAreCachedByIdPersistAcrossContextsAndExpire() throws Exception {
        Owner owner = clinicService.saveOwner(new Owner("Jean", "Coleman", "Lake St", "Monona", "6085552654"), null);
        Integer ownerId = owner.id();
        PetType cat = petTypeRepository.save(new PetType("cat"));
        Pet pet = clinicService.savePet(new Pet("Samantha", LocalDate.of(2012, 9, 4), cat, owner), ownerId);
        clinicService.saveVisit(new Visit(LocalDate.of(2026, 1, 5), "rabies shot", pet), ownerId);
        clinicService.saveVisit(new Visit(LocalDate.of(2026, 1, 15), "neutered", pet), ownerId);
        Owner secondOwner = clinicService.saveOwner(new Owner("Max", "Cole", "First St", "Madison", "6085552655"), null);
        Owner thirdOwner = clinicService.saveOwner(new Owner("Sam", "Cole", "Second St", "Madison", "6085552656"), null);

        long startingEntries = entryCount();
        long startingHits = statistic("HIT_COUNT");
        long startingMisses = statistic("MISS_COUNT");

        Owner first = clinicService.findOwnerById(ownerId);
        assertThat(first.id()).isEqualTo(ownerId);
        assertThat(first.getPets()).hasSize(1);
        assertThat(first.getPets().getFirst().getVisits()).hasSize(2);
        assertThat(entryCount()).isEqualTo(startingEntries + 1);

        Owner second = clinicService.findOwnerById(ownerId);
        assertThat(second).isEqualTo(first);
        awaitStatistics(startingHits + 1, startingMisses + 1);

        try (EmbeddedServer secondServer = startServer("NONE")) {
            ClinicService serviceFromSecondContext = secondServer.getApplicationContext().getBean(ClinicService.class);
            Owner cached = serviceFromSecondContext.findOwnerById(ownerId);
            assertThat(cached.id()).isEqualTo(ownerId);
            assertThat(cached.getPets()).hasSize(1);
            Pet cachedPet = cached.getPets().getFirst();
            assertThat(cachedPet.name()).isEqualTo("Samantha");
            assertThat(cachedPet.birthDate()).isEqualTo(LocalDate.of(2012, 9, 4));
            assertThat(cachedPet.getVisits()).extracting(Visit::date, Visit::description)
                    .containsExactly(
                            tuple(LocalDate.of(2026, 1, 5), "rabies shot"),
                            tuple(LocalDate.of(2026, 1, 15), "neutered"));
            awaitStatistics(startingHits + 2, startingMisses + 1);
        }

        expireEntry(newestEntryHash());
        assertThat(clinicService.findOwnerById(ownerId)).isEqualTo(first);
        awaitStatistics(startingHits + 2, startingMisses + 2);

        clinicService.findOwnerById(secondOwner.id());
        assertThat(entryCount()).isEqualTo(startingEntries + 2);
        awaitStatistics(startingHits + 2, startingMisses + 3);

        clinicService.findOwnerById(thirdOwner.id());
        assertThat(entryCount()).isEqualTo(startingEntries + 3);
        byte[] cleanupKeyHash = newestEntryHash();
        expireEntry(cleanupKeyHash);
        awaitEntryRemoved(cleanupKeyHash);
        awaitStatistics(startingHits + 2, startingMisses + 4);
    }

    @Test
    @Order(Integer.MAX_VALUE) // Closing the CREATE_DROP context can drop the application tables.
    void recreatingTheSchemaClearsUnexpiredOwnerDetails() throws Exception {
        Owner owner = clinicService.saveOwner(new Owner("Before", "Restart", "Old street", "Madison", "1234567890"), null);
        clinicService.findOwnerById(owner.id());
        assertThat(cacheManager.getCache(CACHE_NAME).get(owner.id(), Owner.class)).isPresent();

        try (EmbeddedServer restarted = startServer("CREATE_DROP")) {
            CacheManager<?> restartedCaches = restarted.getApplicationContext().getBean(CacheManager.class);
            assertThat(restartedCaches.getCache(CACHE_NAME).get(owner.id(), Owner.class)).isEmpty();
            assertThat(entryCount()).isZero();
        }
    }

    private EmbeddedServer startServer(String schemaGeneration) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("datasources.default.url", databaseUrl());
        properties.put("datasources.default.username", environment.getProperty(
                "datasources.default.username", String.class).orElse("petclinic"));
        properties.put("datasources.default.password", environment.getProperty(
                "datasources.default.password", String.class).orElse("petclinic"));
        properties.put("datasources.default.driver-class-name", "oracle.jdbc.OracleDriver");
        properties.put("datasources.default.schema-generate", schemaGeneration);
        properties.put("petclinic.sample-data.enabled", false);
        properties.put("micronaut.server.port", -1);
        return ApplicationContext.builder()
                .environments("oracle")
                .properties(properties)
                .run(EmbeddedServer.class);
    }

    private long entryCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM PETCLINIC_CACHE_ENTRY WHERE CACHE_NAME = ?";
        try (Connection connection = dataSourceResolver.resolve(dataSource).getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, CACHE_NAME);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    private long statistic(String statisticName) throws SQLException {
        String sql = "SELECT " + statisticName + " FROM PETCLINIC_CACHE_STATS WHERE CACHE_NAME = ?";
        try (Connection connection = dataSourceResolver.resolve(dataSource).getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, CACHE_NAME);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getLong(1) : 0;
            }
        }
    }

    private byte[] newestEntryHash() throws SQLException {
        String sql = "SELECT KEY_HASH FROM PETCLINIC_CACHE_ENTRY "
                + "WHERE CACHE_NAME = ? ORDER BY CREATED_AT DESC FETCH FIRST 1 ROWS ONLY";
        try (Connection connection = dataSourceResolver.resolve(dataSource).getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, CACHE_NAME);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalStateException("No Oracle cache entry was written");
                }
                return resultSet.getBytes(1);
            }
        }
    }

    private void expireEntry(byte[] keyHash) throws SQLException {
        String sql = "UPDATE PETCLINIC_CACHE_ENTRY "
                + "SET EXPIRES_AT = SYSTIMESTAMP - INTERVAL '1' SECOND "
                + "WHERE CACHE_NAME = ? AND KEY_HASH = ?";
        try (Connection connection = dataSourceResolver.resolve(dataSource).getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, CACHE_NAME);
            statement.setBytes(2, keyHash);
            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException("Could not mark the Oracle cache entry as expired");
            }
        }
    }

    private boolean entryExists(byte[] keyHash) throws SQLException {
        String sql = "SELECT COUNT(*) FROM PETCLINIC_CACHE_ENTRY WHERE CACHE_NAME = ? AND KEY_HASH = ?";
        try (Connection connection = dataSourceResolver.resolve(dataSource).getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, CACHE_NAME);
            statement.setBytes(2, keyHash);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1) > 0;
            }
        }
    }

    private void awaitEntryRemoved(byte[] keyHash) throws Exception {
        await(() -> !entryExists(keyHash), "scheduler cleanup to remove an expired Oracle cache entry");
    }

    private String databaseUrl() {
        return environment.getProperty("datasources.default.url", String.class)
                .orElseThrow(() -> new IllegalStateException("Oracle Test Resources did not provide a datasource URL"));
    }

    private void awaitStatistics(long expectedHits, long expectedMisses) throws Exception {
        await(() -> statistic("HIT_COUNT") >= expectedHits
                        && statistic("MISS_COUNT") >= expectedMisses,
                "expected Oracle cache hits >= " + expectedHits
                        + " and misses >= " + expectedMisses);
    }

    private void await(SqlCondition condition, String description) throws Exception {
        long deadline = System.nanoTime() + WAIT_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.matches()) {
                return;
            }
            Thread.sleep(100);
        }
        fail("Timed out while waiting for " + description);
    }

    @FunctionalInterface
    private interface SqlCondition {
        boolean matches() throws SQLException;
    }
}
