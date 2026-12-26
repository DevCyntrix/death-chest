package com.github.devcyntrix.deathchest.feature.audit;

import com.github.devcyntrix.deathchest.api.audit.AuditItem;
import com.github.devcyntrix.deathchest.api.audit.AuditStore;
import com.google.inject.Singleton;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.logging.Level;
import java.util.logging.Logger;

@Singleton
public class GsonAuditStore extends Thread implements AuditStore {

    private static final Logger LOG = Logger.getLogger(GsonAuditStore.class.getName());
    private static final String format = "audit-%s.csv";
    private final File folder;

    private final BlockingQueue<AuditItem> items = new LinkedBlockingQueue<>();

    public GsonAuditStore(File folder) {
        this.folder = folder;
        if (!this.folder.isDirectory() && !this.folder.mkdirs())
            throw new RuntimeException("Cannot create audit folder \"%s\"".formatted(folder));
        start();
    }

    @Override
    public void audit(AuditItem item) {
        boolean offer = items.offer(item);
        if (!offer) {
            throw new IllegalStateException("Cannot offer audit item to the queue " + item);
        }
    }

    @Override
    public void run() {
        try {
            while (!isInterrupted()) {
                AuditItem item = items.take();

                File file = new File(folder, format.formatted(DATE_FORMAT.format(item.date())));
                try (FileWriter writer = new FileWriter(file, true)) {
                    writer.write(item + "\n");
                } catch (IOException e) {
                    LOG.log(Level.WARNING, "Failed to write the audit file " + file, e); // The next items can still be written
                }
            }
        } catch (InterruptedException ignored) {
        }
    }

    @Override
    public void close() {
        interrupt();
    }
}
