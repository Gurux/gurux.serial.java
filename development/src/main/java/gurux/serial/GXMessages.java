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

package gurux.serial;

import java.util.Locale;
import gurux.common.Messages;

/** Formats this media component's messages through Gurux Common. */
final class GXMessages {
    /** Immutable formatter using this component's own resource class loader. */
    private static final Messages MESSAGES = Messages.forBundle(
            "gurux.serial.Messages", GXMessages.class.getClassLoader());

    /** Prevents construction of the resource access utility. */
    private GXMessages() { }

    /**
     * Formats a complete message using the current display locale.
     * @param key resource identifier
     * @param arguments values for numbered placeholders
     * @return localized message with English fallback
     * @throws java.util.MissingResourceException if the key is missing
     * @throws IllegalArgumentException if the resource pattern is invalid
     * @throws NullPointerException if key is null
     */
    static String get(final String key, final Object... arguments) {
        return MESSAGES.format(key, arguments);
    }

    /**
     * Formats a complete message using an explicitly selected UI locale.
     * @param locale language and value formatting locale
     * @param key resource identifier
     * @param arguments values for numbered placeholders
     * @return localized message with English fallback
     * @throws java.util.MissingResourceException if the key is missing
     * @throws IllegalArgumentException if the resource pattern is invalid
     * @throws NullPointerException if locale or key is null
     */
    static String get(final Locale locale, final String key, final Object... arguments) {
        return MESSAGES.format(locale, key, arguments);
    }
}
