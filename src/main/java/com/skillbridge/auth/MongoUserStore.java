package com.skillbridge.auth;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * MongoDB-backed login store using the official sync driver.
 *
 * <p>Database {@code skillbridge}, collection {@code users}, with a unique index
 * on {@code email}. A short server-selection timeout makes startup fail fast so
 * {@link UserStoreFactory} can fall back to the file store instead of hanging.</p>
 *
 * <p>Inspect the data with: {@code mongosh skillbridge --eval "db.users.find().pretty()"}</p>
 */
public class MongoUserStore implements UserStore {

    public static final String DEFAULT_URI = "mongodb://localhost:27017";
    public static final String DB_NAME = "skillbridge";
    public static final String COLLECTION = "users";

    private final MongoClient client;
    private final MongoCollection<Document> collection;

    public MongoUserStore(String uri) {
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(2500, TimeUnit.MILLISECONDS))
                .build();
        this.client = MongoClients.create(settings);
        MongoDatabase database = client.getDatabase(DB_NAME);
        database.runCommand(new Document("ping", 1));         // fails fast if unreachable
        this.collection = database.getCollection(COLLECTION);
        collection.createIndex(Indexes.ascending("email"), new IndexOptions().unique(true));
    }

    @Override
    public UserAccount findByEmail(String email) {
        if (email == null) {
            return null;
        }
        Document document = collection.find(new Document("email", email.toLowerCase())).first();
        return document == null ? null : toAccount(document);
    }

    @Override
    public boolean exists(String email) {
        return email != null && collection.countDocuments(new Document("email", email.toLowerCase())) > 0;
    }

    @Override
    public void insert(UserAccount account) {
        collection.insertOne(toDocument(account));
    }

    @Override
    public void updateLastLogin(String email, Instant when) {
        collection.updateOne(new Document("email", email.toLowerCase()),
                Updates.set("lastLoginAt", Date.from(when)));
    }

    @Override
    public List<UserAccount> all() {
        List<UserAccount> accounts = new ArrayList<>();
        for (Document document : collection.find()) {
            accounts.add(toAccount(document));
        }
        return accounts;
    }

    @Override
    public String describe() {
        return "MongoDB (" + DB_NAME + "." + COLLECTION + ")";
    }

    /** Closes the driver's connection pool - called on shutdown. */
    public void close() {
        client.close();
    }

    private Document toDocument(UserAccount account) {
        return new Document("email", account.getEmail())
                .append("name", account.getName())
                .append("rollNo", account.getRollNo())
                .append("role", account.getRole().name())
                .append("organization", account.getOrganization())
                .append("passwordHash", account.getPasswordHash())
                .append("salt", account.getSalt())
                .append("iterations", account.getIterations())
                .append("algorithm", "PBKDF2WithHmacSHA256")
                .append("createdAt", Date.from(account.getCreatedAt()))
                .append("lastLoginAt", account.getLastLoginAt() == null ? null : Date.from(account.getLastLoginAt()));
    }

    private UserAccount toAccount(Document document) {
        UserAccount account = new UserAccount(
                document.getString("email"),
                document.getString("name"),
                document.getString("rollNo"),
                Role.valueOf(document.getString("role")),
                document.getString("organization"),
                document.getString("passwordHash"),
                document.getString("salt"),
                document.getInteger("iterations", PasswordHasher.ITERATIONS),
                document.getDate("createdAt") == null ? Instant.now() : document.getDate("createdAt").toInstant());
        Date lastLogin = document.getDate("lastLoginAt");
        if (lastLogin != null) {
            account.setLastLoginAt(lastLogin.toInstant());
        }
        return account;
    }
}
