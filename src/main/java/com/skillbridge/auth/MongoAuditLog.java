package com.skillbridge.auth;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Sorts;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Audit trail in MongoDB: <code>skillbridge.authlog</code>, one document per
 * event with event / email / role / detail / ip / userAgent / at.
 */
public class MongoAuditLog implements AuditLog {

    public static final String COLLECTION = "authlog";

    private final MongoClient client;
    private final MongoCollection<Document> collection;

    private MongoAuditLog(MongoClient client, MongoCollection<Document> collection) {
        this.client = client;
        this.collection = collection;
    }

    static MongoAuditLog connect(String uri) {
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(2500, TimeUnit.MILLISECONDS))
                .build();
        MongoClient client = MongoClients.create(settings);
        MongoDatabase database = client.getDatabase("skillbridge");
        database.runCommand(new Document("ping", 1));
        return new MongoAuditLog(client, database.getCollection(COLLECTION));
    }

    @Override
    public void record(String event, String email, String role, String detail, String ip,
                       String userAgent) {
        try {
            collection.insertOne(new Document("event", event)
                    .append("email", email == null ? "" : email)
                    .append("role", role == null ? "" : role)
                    .append("detail", detail == null ? "" : detail)
                    .append("ip", ip == null ? "" : ip)
                    .append("userAgent", userAgent == null ? "" : userAgent)
                    .append("at", Instant.now().toString()));
        } catch (RuntimeException ignored) {
            // never let logging break a sign-in
        }
    }

    @Override
    public List<AuditEntry> recent(int limit) {
        List<AuditEntry> entries = new ArrayList<>();
        try {
            for (Document doc : collection.find().sort(Sorts.descending("_id")).limit(limit)) {
                entries.add(new AuditEntry(doc.getString("event"), doc.getString("email"),
                        doc.getString("role"), doc.getString("detail"), doc.getString("ip"),
                        doc.getString("userAgent"), doc.getString("at")));
            }
        } catch (RuntimeException ignored) {
            return entries;
        }
        return entries;
    }

    @Override
    public String describe() {
        return "MongoDB skillbridge." + COLLECTION;
    }
}
