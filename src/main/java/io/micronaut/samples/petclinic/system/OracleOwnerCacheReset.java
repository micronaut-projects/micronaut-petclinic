package io.micronaut.samples.petclinic.system;

import io.micronaut.cache.CacheManager;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.event.ApplicationEventListener;
import io.micronaut.core.annotation.Order;
import io.micronaut.core.order.Ordered;
import io.micronaut.runtime.event.ApplicationStartupEvent;
import jakarta.inject.Singleton;

/** Oracle cache tables survive schema recreation, but owner IDs can be reused. */
@Singleton
@Order(Ordered.LOWEST_PRECEDENCE) // Run after OracleCacheSchemaInitializer creates the cache tables.
@Requires(env = "oracle")
@Requires(property = "datasources.default.schema-generate", value = "CREATE_DROP")
record OracleOwnerCacheReset(CacheManager<?> cacheManager) implements ApplicationEventListener<ApplicationStartupEvent> {
    @Override
    public void onApplicationEvent(ApplicationStartupEvent event) {
        cacheManager.getCache("owner-details").invalidateAll();
    }
}
