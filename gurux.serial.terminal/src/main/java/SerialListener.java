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

import gurux.common.GXCommon;
import gurux.common.IGXMediaListener;
import gurux.common.MediaStateEventArgs;
import gurux.common.PropertyChangedEventArgs;
import gurux.common.ReceiveEventArgs;
import gurux.common.TraceEventArgs;
import gurux.serial.GXSerial;

/**
 * Receives serial port events and displays incoming data in the selected format.
 */
public class SerialListener implements IGXMediaListener {
    /**
     * Caller-owned transport observed by this listener.
     */
    private GXSerial s;
    /**
     * Receive display mode: hexadecimal, text, or both.
     */
    private int mode;

    /**
     * Registers this display listener with a caller-owned serial transport.
     *
     * @param target serial transport to observe
     * @param m receive display mode: hexadecimal, text, or both
     */
    public SerialListener(GXSerial target, int m) {
        s = target;
        mode = m;
        s.addListener(this);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onError(Object sender, Exception ex) {
        System.out.println("---------------------------------------");
        System.out.println(ex.getMessage());
        System.out.println("---------------------------------------");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onReceived(Object sender, ReceiveEventArgs e) {
        if (mode == 1) {
            System.out.print(GXCommon.bytesToHex((byte[]) e.getData()));
        } else if (mode == 2) {
            System.out.print(new String((byte[]) e.getData()));
        } else {
            System.out.print(GXConsoleMessages.get("Output", new String((byte[]) e.getData()), GXCommon.bytesToHex((byte[]) e.getData())));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onMediaStateChange(Object sender, MediaStateEventArgs e) {
        System.out.println("---------------------------------------");
        System.out.println(GXConsoleMessages.get("Media", e.getState().toString()));
        System.out.println("---------------------------------------");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onTrace(Object sender, TraceEventArgs e) {
        // TODO Auto-generated method stub

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onPropertyChanged(Object sender, PropertyChangedEventArgs e) {
        // TODO Auto-generated method stub

    }
}
