/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
/**
 *Prevents cooperating SpendWise launches from using the same working directory at once
 * @author ziaho
 */

public class ApplicationLock implements AutoCloseable {

    private static boolean held;
    private final FileChannel channel;
    private boolean closed;

    private ApplicationLock(FileChannel channel) {
        this.channel = channel;
    }

    // Returns null when another application already holds the lock.
    public static synchronized ApplicationLock tryAcquire() throws IOException {
        if (held) {
            return null;
        }
        FileChannel channel = FileChannel.open(Path.of(".spendwise.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        boolean acquired = false;
        try {
            FileLock lock = channel.tryLock();
            if (lock == null) {
                return null;
            }
            ApplicationLock result = new ApplicationLock(channel);
            acquired = true;
            held = true;
            return result;
        } catch (OverlappingFileLockException e) {
            return null;
        } finally {
            if (!acquired) {
                channel.close();
            }
        }
    }

    // Closing the channel releases its lock. Keep the lock file itself.
    @Override
    public void close() throws IOException {
        synchronized (ApplicationLock.class) {
            if (!closed) {
                try {
                    channel.close();
                } finally {
                    closed = true;
                    held = false;
                }
            }
        }
    }
}
