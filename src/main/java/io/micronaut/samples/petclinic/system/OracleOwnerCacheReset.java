package io.micronaut.samples.petclinic.system;

import io.micronaut.cache.CacheManager;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.event.ApplicationEventListener;
import io.micronaut.context.event.StartupEvent;
import jakarta.inject.Singleton;

/** Oracle cache tables survive schema recreation, but owner IDs can be reused. */
@Singleton
@Requires(env = "oracle")
@Requires(property = "datasources.default.schema-generate", value = "CREATE_DROP")
record OracleOwnerCacheReset(CacheManager<?> cacheManager) implements ApplicationEventListener<StartupEvent> {
    @Override
    public void onApplicationEvent(StartupEvent event) {
        cacheManager.getCache("owner-details").invalidateAll();
    }
}
