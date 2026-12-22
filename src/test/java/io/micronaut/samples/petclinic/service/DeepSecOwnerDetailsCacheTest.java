package io.micronaut.samples.petclinic.service;

import io.micronaut.cache.CacheManager;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Requires;
import io.micronaut.samples.petclinic.exception.NotFoundEntityException;
import io.micronaut.samples.petclinic.model.Owner;
import io.micronaut.samples.petclinic.repository.OwnerRepository;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import io.micronaut.test.support.TestPropertyProvider;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@MicronautTest
@Requires(env = "h2")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DeepSecOwnerDetailsCacheTest implements TestPropertyProvider {
    private static final String CACHE_ENABLED = "petclinic.owner-details-cache.enabled";

    @Inject ClinicService clinicService;
    @Inject OwnerRepository ownerRepository;
    @Inject CacheManager<?> cacheManager;

    @Override
    public Map<String, String> getProperties() {
        // Load the real profile setting without starting Oracle or the Entra login flow.
        try (var profile = ApplicationContext.builder("oracle-deepsec").deduceEnvironment(false).build()) {
            var environment = profile.getEnvironment().start();
            return Map.of(CACHE_ENABLED, environment.getRequiredProperty(CACHE_ENABLED, String.class));
        }
    }

    @Test
    void everyLookupReadsTheCurrentOwnerWithoutPopulatingTheCache() throws NotFoundEntityException {
        Owner owner = ownerRepository.save(new Owner("Deep", "Sec", "First address", "Madison", "1234567890"));
        var cache = cacheManager.getCache("owner-details");
        assertThat(clinicService.findOwnerById(owner.id()).address()).isEqualTo("First address");
        assertThat(cache.get(owner.id(), Owner.class)).isEmpty();

        ownerRepository.update(owner.withAddress("Second address"));
        assertThat(clinicService.findOwnerById(owner.id()).address()).isEqualTo("Second address");
        assertThat(cache.get(owner.id(), Owner.class)).isEmpty();
    }
}
