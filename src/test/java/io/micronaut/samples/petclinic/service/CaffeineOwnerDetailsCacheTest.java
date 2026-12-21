package io.micronaut.samples.petclinic.service;

import io.micronaut.cache.CacheManager;
import io.micronaut.context.annotation.Requires;
import io.micronaut.samples.petclinic.exception.NotFoundEntityException;
import io.micronaut.samples.petclinic.model.Owner;
import io.micronaut.samples.petclinic.repository.OwnerRepository;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Behavior tests for owner-detail caching in environments that use Caffeine.
 */
@MicronautTest
@Requires(notEnv = "oracle")
class CaffeineOwnerDetailsCacheTest {

    @Inject
    ClinicService clinicService;

    @Inject
    OwnerRepository ownerRepository;

    @Inject
    CacheManager<?> cacheManager;

    @BeforeEach
    @AfterEach
    void clearOwnerDetailsCache() {
        cacheManager.getCache("owner-details").invalidateAll();
    }

    @Test
    void repeatedLookupsReuseCachedDetailsUntilTheCacheIsCleared() throws NotFoundEntityException {
        Owner original = createOwner("First", "Original address");
        assertThat(clinicService.findOwnerById(original.id()).address()).isEqualTo("Original address");

        ownerRepository.update(original.withAddress("Updated address"));
        assertThat(ownerRepository.findById(original.id()).orElseThrow().address()).isEqualTo("Updated address");
        assertThat(clinicService.findOwnerById(original.id()).address()).isEqualTo("Original address");

        cacheManager.getCache("owner-details").invalidate(original.id());
        assertThat(clinicService.findOwnerById(original.id()).address()).isEqualTo("Updated address");
    }

    @Test
    void differentOwnerIdsHaveIndependentCacheEntries() throws NotFoundEntityException {
        Owner first = createOwner("First", "First address");
        Owner second = createOwner("Second", "Second address");
        assertThat(clinicService.findOwnerById(first.id()).address()).isEqualTo("First address");
        assertThat(clinicService.findOwnerById(second.id()).address()).isEqualTo("Second address");

        ownerRepository.update(first.withAddress("Updated first address"));
        ownerRepository.update(second.withAddress("Updated second address"));

        assertThat(clinicService.findOwnerById(first.id()).address()).isEqualTo("First address");
        assertThat(clinicService.findOwnerById(second.id()).address()).isEqualTo("Second address");

        cacheManager.getCache("owner-details").invalidate(first.id());
        assertThat(clinicService.findOwnerById(first.id()).address()).isEqualTo("Updated first address");
        assertThat(clinicService.findOwnerById(second.id()).address()).isEqualTo("Second address");

        cacheManager.getCache("owner-details").invalidate(second.id());
        assertThat(clinicService.findOwnerById(second.id()).address()).isEqualTo("Updated second address");
    }

    private Owner createOwner(String firstName, String address) {
        return ownerRepository.save(new Owner(
                firstName, "CacheTest", address, "Madison", "1234567890"));
    }
}
