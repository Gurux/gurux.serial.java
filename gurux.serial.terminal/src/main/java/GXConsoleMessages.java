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

/** Formats console messages using the display locale and English fallback. */
final class GXConsoleMessages {
    /** Immutable formatter using the example's resource class loader. */
    private static final gurux.common.Messages MESSAGES = gurux.common.Messages.forBundle(
            "ConsoleMessages", GXConsoleMessages.class.getClassLoader());
    /** Prevents utility construction. */
    private GXConsoleMessages() { }
    /**
     * Formats one complete console message.
     * @param key message resource key
     * @param arguments values for numbered placeholders
     * @return message formatted for the current display locale
     * @throws java.util.MissingResourceException if the key is missing
     * @throws IllegalArgumentException if the resource pattern is invalid
     */
    static String get(final String key, final Object... arguments) {
        return MESSAGES.format(key, arguments);
    }
}
