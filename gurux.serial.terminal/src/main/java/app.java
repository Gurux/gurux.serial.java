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
 * Serial listener retained for existing callers.
 * @deprecated Use {@link SerialListener} instead.
 */
@Deprecated
public class app extends SerialListener {
    /**
     * Creates a listener using the legacy class name.
     * @param target transport to observe
     * @param mode receive display mode
     * @deprecated Use {@link SerialListener#SerialListener(gurux.serial.GXSerial, int)} instead.
     */
    @Deprecated
    public app(final gurux.serial.GXSerial target, final int mode) {
        super(target, mode);
    }
}
