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

/**
 * Legacy entry point for the serial terminal.
 * @deprecated Use {@link SerialTerminal} instead.
 */
@Deprecated
public class mainApp extends SerialTerminal {
    /** Creates the legacy entry point. */
    public mainApp() { }
    /**
     * Starts the serial terminal using the legacy class name.
     * @param args command line options
     * @deprecated Use {@link SerialTerminal#main(String[])} instead.
     */
    @Deprecated
    public static void main(final String[] args) { SerialTerminal.main(args); }
    /**
     * Prints terminal usage using the legacy method name.
     * @deprecated Use {@link SerialTerminal#showHelp()} instead.
     */
    @Deprecated
    static void ShowHelp() { SerialTerminal.showHelp(); }
}
