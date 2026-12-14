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

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import gurux.common.ReceiveEventArgs;
import gurux.serial.GXSerial;

/** Checks retained serial console class names without requiring a serial port. */
public final class GXConsoleCompatibilityCheck {
    /** Prevents construction of the standalone checks. */
    private GXConsoleCompatibilityCheck() { }

    /**
     * Verifies legacy and recommended entry points have identical observable output.
     * @param args unused command line arguments
     * @throws Exception if output capture or a compatibility check fails
     */
    public static void main(final String[] args) throws Exception {
        SerialListener current = new SerialListener(new GXSerial(), 1);
        app legacy = new app(new GXSerial(), 1);
        ReceiveEventArgs received = new ReceiveEventArgs(new byte[] { 1, 2, 3 }, null);
        require(capture(() -> current.onReceived(null, received)).equals(
                capture(() -> legacy.onReceived(null, received))), "Listener output must remain compatible");
        require(capture(() -> SerialTerminal.main(new String[] { "/invalid" })).equals(
                capture(() -> mainApp.main(new String[] { "/invalid" }))),
                "Legacy main must delegate to the recommended entry point");
        require(capture(SerialTerminal::showHelp).equals(capture(mainApp::ShowHelp)),
                "Legacy usage method must delegate to the recommended method");
        require(app.class.isAnnotationPresent(Deprecated.class)
                && mainApp.class.isAnnotationPresent(Deprecated.class),
                "Legacy console types must advertise their replacements");
        require(GXConsoleMessages.get("Port", "COM_TEST").contains("COM_TEST"),
                "Console argument formatting must use packaged resources");
    }

    /**
     * Captures a synchronous console action and restores process output afterwards.
     * @param action action whose output is inspected
     * @return text emitted by the action
     * @throws Exception if the UTF-8 output stream cannot be created
     */
    private static String capture(final Runnable action) throws Exception {
        PrintStream previous = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, "UTF-8")) {
            System.setOut(output);
            action.run();
        } finally {
            System.setOut(previous);
        }
        return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
    }

    /**
     * Checks one compatibility invariant.
     * @param condition expected invariant
     * @param message failure diagnostic
     * @throws AssertionError if the invariant does not hold
     */
    private static void require(final boolean condition, final String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}