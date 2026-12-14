// --------------------------------------------------------------------------
// Gurux Ltd
//
// Copyright (c) Gurux Ltd.
//
// This file is part of Gurux Device Framework.
//
// Commit: $Format:%H$
// Date:   $Format:%cI$
//
// This software is available under either of the following licenses:
//
// 1. GNU General Public License, version 2 only (GPL-2.0-only).
//    See the LICENSE file included with this distribution.
//
// 2. A commercial license granted by Gurux Ltd under a separate written
//    agreement. Use under this option requires a valid commercial license
//    and is governed by the terms of that agreement.
//
// If you have not obtained a commercial license from Gurux Ltd,
// use of this software is governed by GPL-2.0-only.
//
// Commercial licensing: https://www.gurux.fi/
//
// SPDX-License-Identifier: GPL-2.0-only OR LicenseRef-Gurux-Commercial
// --------------------------------------------------------------------------

package example;

import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import gurux.common.Messages;

/**
 * Owns bounded background modem work for one example window.
 * Completion callbacks and dialogs run on the Swing event dispatch thread.
 * Transport close uses the media's independent asynchronous cleanup path.
 */
final class GXExampleSupport implements AutoCloseable {
    /** Resource formatter with an English fallback for unsupported UI locales. */
    private static final Messages MESSAGES = Messages.forBundle(
            "example.ExampleMessages", GXExampleSupport.class.getClassLoader());
    /** Parent window used by error dialogs. */
    private final Component owner;
    /** Single modem worker and at most eight queued operations per window. */
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(0, 1, 1,
            TimeUnit.SECONDS, new ArrayBlockingQueue<Runnable>(8), task -> {
                Thread worker = new Thread(task, "gurux-example-io");
                worker.setDaemon(true);
                return worker;
            });

    /**
     * Creates a background work owner without starting a thread.
     * @param parent parent component for operation errors
     */
    GXExampleSupport(final Component parent) {
        owner = parent;
    }

    /**
     * Formats a complete message using the current display locale.
     * @param key message key
     * @param arguments values for numbered placeholders
     * @return localized message using English fallback when needed
     * @throws java.util.MissingResourceException if the key is missing
     * @throws IllegalArgumentException if the pattern is invalid
     */
    static String message(final String key, final Object... arguments) {
        return MESSAGES.format(key, arguments);
    }

    /**
     * Runs a UI update immediately on the event dispatch thread or queues it.
     * @param update UI action that must not perform blocking I/O
     */
    void ui(final Runnable update) {
        if (SwingUtilities.isEventDispatchThread()) {
            update.run();
        } else {
            SwingUtilities.invokeLater(update);
        }
    }

    /**
     * Reports an operation failure on the event dispatch thread.
     * @param failure failure, optionally wrapped in a completion exception
     */
    void error(final Throwable failure) {
        Throwable cause = failure;
        while (cause instanceof CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        final String detail = cause.getLocalizedMessage();
        ui(() -> JOptionPane.showMessageDialog(owner, message("OperationFailed", detail)));
    }

    /**
     * Observes a transport operation without blocking the caller.
     * @param operation future owned by the media
     * @param settled UI action run after success or failure
     */
    void observe(final CompletableFuture<?> operation, final Runnable settled) {
        operation.whenComplete((value, failure) -> ui(() -> {
            settled.run();
            if (failure != null) {
                error(failure);
            }
        }));
    }

    /**
     * Queues one blocking modem operation outside the event dispatch thread.
     * @param <T> operation result type
     * @param operation blocking work with exclusive use of the modem worker
     * @param completed UI action receiving the result only on success
     */
    <T> void execute(final Callable<T> operation, final Consumer<T> completed) {
        execute(operation, completed, () -> { });
    }

    /**
     * Queues bounded modem work; rejection and operation failures reach the UI.
     * Closing the media is responsible for interrupting its underlying I/O.
     * @param <T> operation result type
     * @param operation blocking work performed by the window's modem worker
     * @param completed UI action receiving successful results
     * @param settled UI action run after success, failure or queue rejection
     */
    <T> void execute(final Callable<T> operation, final Consumer<T> completed,
            final Runnable settled) {
        try {
            executor.execute(() -> {
                try {
                    T result = operation.call();
                    ui(() -> {
                        try {
                            completed.accept(result);
                        } finally {
                            settled.run();
                        }
                    });
                } catch (Exception failure) {
                    ui(() -> { settled.run(); error(failure); });
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException failure) {
            ui(() -> { settled.run(); error(failure); });
        }
    }

    /** Cancels queued modem work after transport cleanup; never waits on the UI. */
    @Override
    public void close() {
        executor.shutdownNow();
    }
}
