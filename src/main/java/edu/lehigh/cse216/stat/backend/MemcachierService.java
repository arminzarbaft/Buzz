package edu.lehigh.cse216.stat.backend;

import net.spy.memcached.AddrUtil;
import net.spy.memcached.ConnectionFactoryBuilder;
import net.spy.memcached.MemcachedClient;
import net.spy.memcached.auth.AuthDescriptor;
import net.spy.memcached.auth.PlainCallbackHandler;

import java.io.IOException;

/**
 * Service class for Memcachier caching operations.
 * Uses SASL authentication for secure connection to Memcachier.
 * Singleton pattern ensures single client instance.
 */
public class MemcachierService {

    private static MemcachierService instance;
    private MemcachedClient client;
    private boolean enabled;

    private static final int FILE_CACHE_TTL = 15 * 60;
    private static final int SESSION_CACHE_TTL = 24 * 60 * 60;
    private static final long MAX_CACHE_FILE_SIZE = 1024 * 1024;

    /**
     * Private constructor - initializes the Memcached client.
     */
    private MemcachierService() {
        try {
            initializeClient();
            enabled = true;
            System.out.println("MemcachierService initialized successfully");
        } catch (Exception e) {
            System.err.println("Failed to initialize MemcachierService: " + e.getMessage());
            System.err.println("Caching will be disabled");
            enabled = false;
        }
    }

    /**
     * Initialize the Memcached client with SASL authentication.
     */
    private void initializeClient() throws IOException {
        String servers = System.getenv("MEMCACHIER_SERVERS");
        String username = System.getenv("MEMCACHIER_USERNAME");
        String password = System.getenv("MEMCACHIER_PASSWORD");

        if (servers == null || servers.isEmpty()) {
            throw new IOException("MEMCACHIER_SERVERS environment variable not set");
        }

        ConnectionFactoryBuilder builder = new ConnectionFactoryBuilder()
                .setProtocol(ConnectionFactoryBuilder.Protocol.BINARY);

        if (username != null && !username.isEmpty() && password != null && !password.isEmpty()) {
            AuthDescriptor auth = new AuthDescriptor(
                    new String[]{"PLAIN"},
                    new PlainCallbackHandler(username, password)
            );
            builder.setAuthDescriptor(auth);
        }

        this.client = new MemcachedClient(
                builder.build(),
                AddrUtil.getAddresses(servers.replace(",", " "))
        );
    }

    /**
     * Get the singleton instance of MemcachierService.
     *
     * @return The MemcachierService instance
     */
    public static synchronized MemcachierService getInstance() {
        if (instance == null) {
            instance = new MemcachierService();
        }
        return instance;
    }

    /**
     * Check if caching is enabled.
     *
     * @return true if Memcachier is connected and operational
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Store a value in the cache.
     *
     * @param key        The cache key
     * @param value      The value to cache
     * @param ttlSeconds Time to live in seconds
     */
    public void put(String key, Object value, int ttlSeconds) {
        if (!enabled || client == null) {
            return;
        }
        try {
            client.set(key, ttlSeconds, value);
        } catch (Exception e) {
            System.err.println("Cache put failed for key " + key + ": " + e.getMessage());
        }
    }

    /**
     * Retrieve a value from the cache.
     *
     * @param key The cache key
     * @return The cached value, or null if not found
     */
    public Object get(String key) {
        if (!enabled || client == null) {
            return null;
        }
        try {
            return client.get(key);
        } catch (Exception e) {
            System.err.println("Cache get failed for key " + key + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Delete a value from the cache.
     *
     * @param key The cache key
     */
    public void delete(String key) {
        if (!enabled || client == null) {
            return;
        }
        try {
            client.delete(key);
        } catch (Exception e) {
            System.err.println("Cache delete failed for key " + key + ": " + e.getMessage());
        }
    }

    /**
     * Cache file content if it's small enough.
     *
     * @param fileId   The file ID (used to generate cache key)
     * @param content  The file content as bytes
     */
    public void cacheFileContent(String fileId, byte[] content) {
        if (content.length <= MAX_CACHE_FILE_SIZE) {
            put("file:" + fileId, content, FILE_CACHE_TTL);
        }
    }

    /**
     * Retrieve cached file content.
     *
     * @param fileId The file ID
     * @return The cached content, or null if not in cache
     */
    public byte[] getCachedFileContent(String fileId) {
        Object cached = get("file:" + fileId);
        if (cached instanceof byte[]) {
            return (byte[]) cached;
        }
        return null;
    }

    /**
     * Cache a user session.
     *
     * @param googleId The user's Google ID
     * @param sessionData The session data to cache
     */
    public void cacheSession(String googleId, Object sessionData) {
        put("session:" + googleId, sessionData, SESSION_CACHE_TTL);
    }

    /**
     * Retrieve a cached session.
     *
     * @param googleId The user's Google ID
     * @return The cached session data, or null if not found
     */
    public Object getCachedSession(String googleId) {
        return get("session:" + googleId);
    }

    /**
     * Invalidate a cached session.
     *
     * @param googleId The user's Google ID
     */
    public void invalidateSession(String googleId) {
        delete("session:" + googleId);
    }

    /**
     * Shutdown the Memcached client gracefully.
     */
    public void shutdown() {
        if (client != null) {
            client.shutdown();
        }
    }
}
