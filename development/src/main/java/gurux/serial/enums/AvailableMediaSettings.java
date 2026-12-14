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

package gurux.serial.enums;

import java.util.HashMap;

/**
 * Describes available settings for the media.
 */
public enum AvailableMediaSettings {
    /**
     * All network properties are shown.
     */
    ALL(-1), /**
              * Is Server is shown.
              */
    SERVER(0x1), /**
                  * Network protocol is shown.
                  */
    PROTOCOL(0x2), /**
                    * Port number is shown.
                    */
    PORT(0x4), /**
                * Host Name is shown.
                */
    HOST(0x8);

    /**
     * Integer value of enumeration.
     */
    private int intValue;

    /**
     * Collection of integer and enumeration values.
     */
    private static java.util.HashMap<Integer, AvailableMediaSettings> mappings;

    /**
     * Get mappings.
     *
     * @return Hash map of enumeration and integer values.
     */
    private static HashMap<Integer, AvailableMediaSettings> getMappings() {
        synchronized (AvailableMediaSettings.class) {
            if (mappings == null) {
                mappings = new HashMap<Integer, AvailableMediaSettings>();
            }
        }
        return mappings;
    }

    /**
     * Constructor.
     *
     * @param value
     *            Integer value for enumerator.
     */
    AvailableMediaSettings(final int value) {
        intValue = value;
        synchronized (AvailableMediaSettings.class) {
            getMappings().put(value, this);
        }
    }

    /**
     * Get enemerator's integer value.
     *
     * @return Integer value of enumerator.
     */
    public int getValue() {
        return intValue;
    }

    /**
     * Get enumerator from integer value.
     *
     * @param value
     *            integer value.
     * @return Enumerator value.
     */
    public static AvailableMediaSettings forValue(final int value) {
        return getMappings().get(value);
    }
}