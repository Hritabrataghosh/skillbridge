package com.skillbridge;

import com.skillbridge.cli.ConsoleApp;
import com.skillbridge.repository.DataStore;
import com.skillbridge.repository.DataSync;
import com.skillbridge.repository.DataSyncs;
import com.skillbridge.service.SeedData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Entry point. Run it from the project root so that data/ and reports/
 * resolve correctly:
 *
 * <pre>
 *   javac -d out $(find src -name "*.java")   (macOS / Linux)
 *   java -cp out com.skillbridge.Main
 * </pre>
 *
 * Flags: --reset deletes the saved flat files and re-seeds the demo dataset.
 */
public class Main {

    public static void main(String[] args) {
        Path dataDir = Paths.get("data");
        Path reportsDir = Paths.get("reports");
        boolean reset = args.length > 0 && "--reset".equalsIgnoreCase(args[0]);
        DataStore store = new DataStore(dataDir);
        DataSync mirror = DataSyncs.create(dataDir);
        store.attachSync(mirror);

        try {
            if (reset) {
                deleteIfExists(dataDir.resolve("students.txt"));
                deleteIfExists(dataDir.resolve("opportunities.txt"));
                deleteIfExists(dataDir.resolve("applications.txt"));
            } else {
                store.load();
            }
        } catch (IOException exception) {
            System.out.println("(starting fresh - could not read saved data: "
                    + exception.getMessage() + ")");
        }

        if (store.getStudents().isEmpty()) {
            SeedData.seed(store);
            System.out.println("(demo dataset seeded: 12 students, 5 postings, 7 applications)");
        }

        System.out.println("(data store: " + store.syncDescription() + ")");
        new ConsoleApp(store, reportsDir).run();
    }

    private static void deleteIfExists(Path path) throws IOException {
        if (Files.exists(path)) {
            Files.delete(path);
        }
    }
}
