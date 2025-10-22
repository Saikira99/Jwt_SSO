package com.example.jwtsso.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class InMemoryLogAppender extends AppenderBase<ILoggingEvent> {

    private static final Logger logger = LoggerFactory.getLogger(InMemoryLogAppender.class);
    private static final int MAX_SIZE = 1000; // Keep last 1000 log entries in memory
    private final LinkedList<ILoggingEvent> events = new LinkedList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    @Override
    public void start() {
        super.start();
        logger.info("InMemoryLogAppender started - max capacity: {} entries", MAX_SIZE);
    }

    @Override
    public void stop() {
        super.stop();
        logger.info("InMemoryLogAppender stopped - total events captured: {}", events.size());
    }

    @Override
    protected void append(ILoggingEvent eventObject) {
        lock.writeLock().lock();
        try {
            if (events.size() >= MAX_SIZE) {
                events.removeFirst();
            }
            events.add(eventObject);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<ILoggingEvent> getEvents() {
        lock.readLock().lock();
        try {
            return new LinkedList<>(events);
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<ILoggingEvent> getEvents(int count) {
        lock.readLock().lock();
        try {
            int size = events.size();
            int startIndex = Math.max(0, size - count);
            return new LinkedList<>(events.subList(startIndex, size));
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<ILoggingEvent> getEventsByLevel(String level, int maxResults) {
        lock.readLock().lock();
        try {
            return events.stream()
                    .filter(event -> event.getLevel().toString().equalsIgnoreCase(level))
                    .limit(maxResults)
                    .toList();
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<ILoggingEvent> searchEvents(String keyword, int maxResults) {
        lock.readLock().lock();
        try {
            String lowerKeyword = keyword.toLowerCase();
            return events.stream()
                    .filter(event -> event.getFormattedMessage().toLowerCase().contains(lowerKeyword))
                    .limit(maxResults)
                    .toList();
        } finally {
            lock.readLock().unlock();
        }
    }

    public void clear() {
        lock.writeLock().lock();
        try {
            int clearedCount = events.size();
            events.clear();
            logger.info("Cleared {} log entries from memory", clearedCount);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public int getSize() {
        lock.readLock().lock();
        try {
            return events.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    public static InMemoryLogAppender getInstance() {
        try {
            ch.qos.logback.classic.Logger root =
                    (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(
                            ch.qos.logback.classic.Logger.ROOT_LOGGER_NAME);

            return (InMemoryLogAppender) root.getAppender("IN_MEMORY");
        } catch (Exception e) {
            logger.error("Error getting InMemoryLogAppender instance: {}", e.getMessage());
            return null;
        }
    }

    public static boolean isConfigured() {
        return getInstance() != null;
    }
}