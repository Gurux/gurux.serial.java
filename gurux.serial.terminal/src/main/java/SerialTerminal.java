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
import gurux.io.BaudRate;
import gurux.io.Parity;
import gurux.io.StopBits;
import gurux.serial.GXSerial;

/**
 * Command line serial terminal with configurable port and framing options.
 */
public class SerialTerminal {

    /**
     * Starts the example application using the supplied command line options.
     *
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        try {
            byte[] data = null;
            String port = null;
            int databits = 8;
            BaudRate baudRate = BaudRate.BAUD_RATE_9600;
            Parity parity = Parity.NONE;
            StopBits stopbits = StopBits.ONE;
            boolean hex = false;
            if (args.length == 0) {
                showHelp();
                System.out.println(GXConsoleMessages.get("Availableserialports"));
                System.out.println("------------------------------------");
                for (String it : GXSerial.getPortNames()) {
                    System.out.println(it);
                }
                return;
            }
            for (String it : args) {
                String item = it.trim();
                if (item.startsWith("/sp=")) {
                    port = item.replaceFirst("/sp=", "");
                } else if (item.startsWith("/r=")) {
                    baudRate = BaudRate.forValue(
                            Integer.parseInt(item.replaceFirst("/r=", "")));
                } else if (item.startsWith("/d=")) {
                    databits = Integer.parseInt(item.replaceFirst("/d=", ""));
                } else if (item.startsWith("/p=")) {
                    parity = Parity.valueOf(item.replaceFirst("/p=", ""));
                } else if (item.startsWith("/s=")) {
                    stopbits = StopBits.valueOf(item.replaceFirst("/s=", ""));
                } else if (item.startsWith("/h=")) {
                    data = GXCommon.hexToBytes(item.replaceFirst("/h=", ""));
                    hex = true;
                } else if (item.startsWith("/a=")) {
                    data = item.replaceFirst("/a=", "")
                            .replaceAll("\\\\r", "\\\r")
                            .replaceAll("\\\\n", "\\\n").getBytes();
                } else {
                    showHelp();
                    return;
                }
            }
            if (port == null) {
                showHelp();
                return;
            }
            GXSerial s = new GXSerial();
            s.setPortName(port);
            s.setBaudRate(baudRate);
            s.setDataBits(databits);
            s.setParity(parity);
            s.setStopBits(stopbits);
            System.out.println(GXConsoleMessages.get("OpeningSerialport"));
            System.out.println(GXConsoleMessages.get("Port", s.getPortName()));
            System.out.println(GXConsoleMessages.get("BaudRate", s.getBaudRate()));
            System.out.println(GXConsoleMessages.get("DataBits", String.valueOf(s.getDataBits())));
            System.out.println(GXConsoleMessages.get("Parity", String.valueOf(s.getParity())));
            System.out.println(GXConsoleMessages.get("StopBits", String.valueOf(s.getStopBits())));
            SerialListener listener = new SerialListener(s, 1);
            try {
            s.open();
            int v;
            System.out.println("------------------------------------");
            System.out.println(GXConsoleMessages.get("SerialportopenPressxtoclose"));
            System.out.println("------------------------------------");
            if (data != null) {
                System.out.println(GXConsoleMessages.get("Output2", new String(data), GXCommon.bytesToHex(data)));
                s.send(data, null);
            }
            byte[] tmp = new byte[1];
            while ((v = System.in.read()) != -1 && v != 'x') {
                tmp[0] = (byte) v;
                System.out.println(
                        GXConsoleMessages.get("Output2", (char) v, GXCommon.bytesToHex(tmp)));
                s.send(tmp, null);
            }
            } finally {
                s.close();
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    /**
     * Show help.
     */
    static void showHelp() {
        System.out.println(GXConsoleMessages.get("guruxserialterminalcommmands"));
        System.out.println("------------------------------------");
        System.out.println(GXConsoleMessages.get("guruxserialterminalspCOM1p"));
        System.out
                .println(GXConsoleMessages.get("spserialportExampleCOM1devTTYUSB0"));
        System.out.println(GXConsoleMessages.get("rSerialportbaudrate9600isdefault"));
        System.out.println(GXConsoleMessages.get("dSerialportdatabits8isdefault"));
        System.out.println(GXConsoleMessages.get("pSerialportParityNONEisdefault"));
        System.out.println(GXConsoleMessages.get("sSerialportstopbitsONEisdefault"));
        System.out.println(GXConsoleMessages.get("aASCIIdatatosend"));
        System.out.println(GXConsoleMessages.get("hHexdatatosend"));
        System.out.println(GXConsoleMessages.get("eEndofDataisdefault"));
        System.out.println("------------------------------------");
    }
    /** Creates an instance with the documented default settings. */
    public SerialTerminal() {
    }
}
