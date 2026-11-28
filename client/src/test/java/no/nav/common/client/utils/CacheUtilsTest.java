package no.nav.common.client.utils;

import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

@SuppressWarnings("Convert2Lambda")
public class CacheUtilsTest {

    @Test
    public void skal_cache_for_samme_key() {
        Cache<String, String> cache = Caffeine.newBuilder().maximumSize(5).build();

        // Cannot spy on lambdas
        Supplier<String> supplier = spy(new Supplier<>() {
            @Override
            public String get() {
                return "value";
            }
        });

        CacheUtils.tryCacheFirst(cache, "key1", supplier);
        CacheUtils.tryCacheFirst(cache, "key1", supplier);

        verify(supplier, times(1)).get();
    }

    @Test
    public void skal_ikke_cache_for_forskjellig_keys() {
        Cache<String, String> cache = Caffeine.newBuilder().maximumSize(5).build();

        // Cannot spy on lambdas
        Supplier<String> supplier = spy(new Supplier<>() {
            @Override
            public String get() {
                return "value";
            }
        });

        CacheUtils.tryCacheFirst(cache, "key1", supplier);
        CacheUtils.tryCacheFirst(cache, "key2", supplier);

        verify(supplier, times(2)).get();
    }

    @Test
    public void skal_ikke_cache_null() {
        Cache<String, String> cache = Caffeine.newBuilder().maximumSize(5).build();

        // Cannot spy on lambdas
        Supplier<String> supplier = spy(new Supplier<>() {
            @Override
            public String get() {
                return null;
            }
        });

        CacheUtils.tryCacheFirst(cache, "key1", supplier);
        CacheUtils.tryCacheFirst(cache, "key1", supplier);

        verify(supplier, times(2)).get();
    }
}
