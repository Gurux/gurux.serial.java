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

import gurux.common.GXMediaBase;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import gurux.common.GXCommon;
import gurux.common.GXSynchronousMediaBase;
import gurux.common.IGXMedia2;
import gurux.common.ReceiveEventArgs;
import gurux.common.TraceEventArgs;
import gurux.common.enums.MediaState;
import gurux.common.enums.TraceLevel;
import gurux.common.enums.TraceTypes;
import gurux.io.BaudRate;
import gurux.io.Handshake;
import gurux.io.NativeCode;
import gurux.io.Parity;
import gurux.io.StopBits;
import gurux.serial.enums.AvailableMediaSettings;

/**
 * The GXSerial component determines methods that make the communication
 * possible using serial port connection.
 */
public class GXSerial extends GXMediaBase implements IGXMedia2 {

    /**
     * Delay between receive polls, in milliseconds.
     */
    private int receiveDelay;

    /**
     * Asynchronous reply timeout configured through the media contract.
     */
    private int asyncWaitTime;

    /**
     * Read buffer size.
     */
    static final int DEFUALT_READ_BUFFER_SIZE = 256;

    /**
     * Amount of default data bits.
     */
    static final int DEFAULT_DATA_BITS = 8;

    // Values are saved if port is not open and user try to set them.
    /**
     * Serial port baud rate.
     */
    private BaudRate baudRate = BaudRate.BAUD_RATE_9600;
    /**
     * Used data bits.
     */
    private int dataBits = DEFAULT_DATA_BITS;
    /**
     * Stop bits.
     */
    private StopBits stopBits = StopBits.ONE;
    /**
     * Used parity.
     */
    private Parity parity = Parity.NONE;

    /**
     * Closing handle for serial port library.
     */
    private long closing = 0;
    /**
     * Write timeout.
     */
    private int writeTimeout;
    /**
     * Read timeout.
     */
    private int readTimeout;
    /**
     * Is serial port initialized.
     */
    private static boolean initialized;
    /**
     * Read buffer size.
     */
    private int readBufferSize;
    /**
     * Receiver thread.
     */
    private GXSerialReceiver receiver;
    /**
     * Handle to serial port.
     */
    private volatile int hWnd;
    /** Protects native handle transfer; never held while closing or awaiting I/O. */
    private final Object portLifecycle = new Object();
    /**
     * Name of serial port.
     */
    private String portName;

    /**
     * Trace level.
     */
    private TraceLevel trace = TraceLevel.OFF;
    /**
     * End of packet.
     */
    private Object eop;
    /**
     * Configurable settings.
     */
    private int configurableSettings;

    /**
     * Constructor.
     */
    public GXSerial() {
        initialize();
        readBufferSize = DEFUALT_READ_BUFFER_SIZE;
        syncBase = new ReceiveBuffer(readBufferSize);
        setConfigurableSettings(AvailableMediaSettings.ALL.getValue());
    }

    /**
     * Constructor.
     *
     * @param port
     *            Serial port.
     * @param baudRateValue
     *            Baud rate.
     * @param dataBitsValue
     *            Data bits.
     * @param parityValue
     *            Parity.
     * @param stopBitsValue
     *            Stop bits.
     */
    public GXSerial(final String port, final BaudRate baudRateValue, final int dataBitsValue, final Parity parityValue,
            final StopBits stopBitsValue) {
        initialize();
        readBufferSize = DEFUALT_READ_BUFFER_SIZE;
        syncBase = new ReceiveBuffer(readBufferSize);
        setConfigurableSettings(AvailableMediaSettings.ALL.getValue());
        setPortName(port);
        setBaudRate(baudRateValue);
        setDataBits(dataBitsValue);
        setParity(parityValue);
        setStopBits(stopBitsValue);
    }

    /**
     * Is Windows operating system.
     *
     * @param os
     *            Operating system name.
     * @return True if Windows.
     */
    static boolean isWindows(final String os) {
        return (os.indexOf("win") >= 0);
    }

    /**
     * Is Mac operating system.
     *
     * @param os
     *            Operating system name.
     * @return True if Mac.
     */
    static boolean isMac(final String os) {
        return os.contains("mac") || os.equals("darwin");
    }

    /**
     * Is Unix operating system.
     *
     * @param os
     *            Operating system name.
     * @return True if Unix.
     */
    static boolean isUnix(final String os) {
        return (os.indexOf("nix") >= 0 || os.indexOf("nux") >= 0 || os.indexOf("aix") >= 0);
    }

    /**
     * Is Solaris operating system.
     *
     * @param os
     *            Operating system name.
     * @return True if Solaris.
     */
    static boolean isSolaris(final String os) {
        return (os.indexOf("sunos") >= 0);
    }

    /**
     * Selects the native resource directory for the running JVM.
     * @param os lowercase operating system name
     * @param arch JVM architecture
     * @param is32Bit whether the JVM is 32-bit
     * @return resource directory
     */
    static String nativeDirectory(final String os, final String arch, final boolean is32Bit) {
        if (isMac(os)) {
            return "macOS";
        }
        if (isWindows(os)) {
            if (is32Bit) {
                return "win32";
            } else {
                return "win64";
            }
        } else if (isUnix(os)) {
            if (arch.indexOf("aarch64") != -1) {
                return "aarch64";
            } else if (arch.indexOf("arm") != -1) {
                if (is32Bit) {
                    return "linux32Arm";
                } else {
                    return "linux64Arm";
                }
            } else {
                if (is32Bit) {
                    return "linux86Amd";
                } else {
                    return "linux64Amd";
                }
            }
        } else {
            throw new RuntimeException(GXMessages.get("UnsupportedOperatingSystem", os));
        }
    }

    /**
     * Initialize Gurux serial port library.
     */
    private static synchronized void initialize() {
        if (!initialized) {
            String path = nativeDirectory(System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT),
                    System.getProperty("os.arch"), "32".equals(System.getProperty("sun.arch.data.model")));
            String library = System.mapLibraryName("gurux.serial.java");
            File file;
            try {
                file = File.createTempFile("gurux.serial.java", library.substring(library.lastIndexOf('.')));
            } catch (IOException e1) {
                throw new RuntimeException(GXMessages.get("NativeLibraryLoadFailed", path + "/gurux.serial.java"));
            }
            try (InputStream in =
                    GXSerial.class.getResourceAsStream("/" + path + "/" + library)) {
                Files.copy(in, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                file.deleteOnExit();
                System.load(file.getAbsolutePath());
                initialized = true;
            } catch (Exception e) {
                throw new RuntimeException(GXMessages.get("NativeLibraryLoadFailedDetails", path + "/gurux.serial.java", e.toString()));
            }
        }
    }

    /**
     * Gets an array of serial port names for the current computer.
     *
     * @return Collection of available serial ports.
     */
    public static String[] getPortNames() {
        initialize();
        return NativeCode.getPortNames();
    }

    /**
     * Get baud rates supported by given serial port.
     *
     * @param portName
     *            Name of serial port.
     * @return Collection of available baud rates.
     */
    public static final BaudRate[] getAvailableBaudRates(final String portName) {
        return new BaudRate[] { BaudRate.BAUD_RATE_300, BaudRate.BAUD_RATE_600, BaudRate.BAUD_RATE_1800,
                BaudRate.BAUD_RATE_2400, BaudRate.BAUD_RATE_4800, BaudRate.BAUD_RATE_9600, BaudRate.BAUD_RATE_19200,
                BaudRate.BAUD_RATE_38400, BaudRate.BAUD_RATE_57600, BaudRate.BAUD_RATE_115200 };
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final TraceLevel getTrace() {
        return trace;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setTrace(final TraceLevel value) {
        trace = value;
        syncBase.setTrace(value);
    }

    /**
     * Notify clients from error occurred.
     *
     * @param ex
     *            Occurred error.
     */
    final void notifyError(final RuntimeException ex) {
        dispatchError(ex);
    }

    /**
     * Notify clients from new data received.
     *
     * @param e
     *            Received event argument.
     */
    final void notifyReceived(final ReceiveEventArgs e) {
        dispatchReceived(e);
    }

    /**
     * Notify clients from trace events.
     *
     * @param e
     *            Trace event argument.
     */
    final void notifyTrace(final TraceEventArgs e) {
        dispatchTrace(e);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final int getConfigurableSettings() {
        return configurableSettings;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setConfigurableSettings(final int value) {
        configurableSettings = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final boolean properties(final javax.swing.JFrame parent) {
        GXSettings dlg = new GXSettings(parent, true, this);
        dlg.pack();
        dlg.setVisible(true);
        return dlg.isAccepted();
    }

    /**
     * Displays the copyright of the control, user license, and version
     * information, in a dialog box.
     */
    public final void aboutBox() {
        throw new UnsupportedOperationException();
    }

    /**
     * Writes one payload on the owning transport worker.
     * @param data outgoing payload
     * @param target optional destination
     * @throws Exception if the transport cannot write the payload
     */
    private void sendTransport(final Object data, final String target) throws Exception {
        if (hWnd == 0) {
            throw new IllegalStateException(GXMessages.get("MediaClosed"));
        }
        if (trace == TraceLevel.VERBOSE) {
            notifyTrace(new TraceEventArgs(TraceTypes.SENT, data));
        }
        // Reset last position if end of packet is used.
        synchronized (syncBase.getSync()) {
            syncBase.resetLastPosition();
        }
        byte[] buff = GXSynchronousMediaBase.getAsByteArray(data);
        if (buff == null) {
            throw new IllegalArgumentException(GXMessages.get("InvalidData"));
        }
        NativeCode.write(hWnd, buff, writeTimeout);
        addBytesSent(buff.length);
    }

    /**
     * Acquires the transport on the lifecycle worker and publishes readiness.
     * @throws Exception if configuration or connection acquisition fails
     */
    @Override
    protected final void openTransport() throws Exception {
        closeTransport();
        syncBase = new ReceiveBuffer(readBufferSize);
        syncBase.open();
        syncBase.setTrace(trace);
        try {
            if (portName == null || portName == "") {
                throw new IllegalArgumentException(GXMessages.get("PortNotSelected"));
            }
            synchronized (syncBase.getSync()) {
                syncBase.resetLastPosition();
            }
            notifyMediaStateChange(MediaState.OPENING);
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException();
            }
            if (trace.ordinal() >= TraceLevel.INFO.ordinal()) {
                String eopString = GXMessages.get("NoEndOfPacket");
                if (getEop() instanceof byte[]) {
                    eopString = GXCommon.bytesToHex((byte[]) getEop());
                } else if (getEop() != null) {
                    eopString = getEop().toString();
                }
                notifyTrace(new TraceEventArgs(TraceTypes.INFO,
                        GXMessages.get("SerialSettings", getPortName(), getBaudRate(),
                                getDataBits(), getParity(), getStopBits(), eopString)));
            }
            long[] tmp = new long[1];
            hWnd = NativeCode.openSerialPort(portName, tmp);
            closing = tmp[0];
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException();
            }
            // If user has change values before open.
            if (baudRate != BaudRate.BAUD_RATE_9600) {
                setBaudRate(baudRate);
            }
            if (dataBits != DEFAULT_DATA_BITS) {
                setDataBits(dataBits);
            }
            if (parity != Parity.NONE) {
                setParity(parity);
            }
            if (stopBits != StopBits.ONE) {
                setStopBits(stopBits);
            }
            setRtsEnable(true);
            setDtrEnable(true);
            receiver = new GXSerialReceiver(hWnd);
            receiver.start();
            notifyMediaStateChange(MediaState.OPEN);
        } catch (Exception ex) {
            closeTransport();
            throw ex;
        }
    }

    /** Releases transport resources, including a partially acquired connection. */
    @Override
    protected final void closeTransport() {
        final int handle;
        final long token;
        final GXSerialReceiver worker;
        final GXSynchronousMediaBase buffer;
        synchronized (portLifecycle) {
            handle = hWnd;
            hWnd = 0;
            token = closing;
            worker = receiver;
            receiver = null;
            buffer = syncBase;
        }
        buffer.close();
        if (worker != null) {
            worker.interrupt();
        }
        if (handle == 0) {
            return;
        }
        try {
            notifyMediaStateChange(MediaState.CLOSING);
        } finally {
            try {
                closePort(handle, token);
            } finally {
                try {
                    awaitReceiver(worker);
                } finally {
                    resetBytesSent();
                    notifyMediaStateChange(MediaState.CLOSED);
                }
            }
        }
    }

    /**
     * Used baud rate for communication. Can be changed without disconnecting.
     *
     * @return Used baud rate.
     */
    public final BaudRate getBaudRate() {
        if (hWnd == 0) {
            return baudRate;
        }
        return BaudRate.forValue(NativeCode.getBaudRate(hWnd));
    }

    /**
     * Set new baud rate.
     *
     * @param value
     *            New baud rate.
     */
    public final void setBaudRate(final BaudRate value) {
        boolean change = getBaudRate() != value;
        if (change) {
            if (hWnd == 0) {
                baudRate = value;
            } else {
                NativeCode.setBaudRate(hWnd, value.getValue());
            }
            notifyPropertyChanged("BaudRate");
        }
    }

    /**
     * Get break state.
     *
     * @return True if the port is in a break state; otherwise, false.
     */
    public final boolean isBreakState() {
        return NativeCode.getBreakState(hWnd);
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isBreakState()}
     * @deprecated Use {@link #isBreakState()} instead.
     */
    @Deprecated
    public final boolean getBreakState() {
        return isBreakState();
    }

    /**
     * Set break state.
     *
     * @param value
     *            True if the port is in a break state; otherwise, false.
     */
    public final void setBreakState(final boolean value) {
        boolean change;
        change = isBreakState() != value;
        if (change) {
            NativeCode.setBreakState(hWnd, value);
            notifyPropertyChanged("BreakState");
        }
    }

    /**
     * Gets the number of bytes in the receive buffer.
     *
     * @return Amount of read bytes.
     */
    public final int getBytesToRead() {
        return NativeCode.getBytesToRead(hWnd);
    }

    /**
     * Gets the number of bytes in the send buffer.
     *
     * @return Amount of bytes to write in the send buffer.
     */
    public final int getBytesToWrite() {
        return NativeCode.getBytesToWrite(hWnd);
    }

    /**
     * Gets the state of the Carrier Detect line for the port.
     *
     * @return Is Carrier Detect in holding state.
     */
    public final boolean isCdHolding() {
        return NativeCode.getCDHolding(hWnd);
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isCdHolding()}
     * @deprecated Use {@link #isCdHolding()} instead.
     */
    @Deprecated
    public final boolean getCDHolding() {
        return isCdHolding();
    }

    /**
     * Gets the state of the Clear-to-Send line.
     *
     * @return Clear-to-Send state.
     */
    public final boolean isCtsHolding() {
        return NativeCode.getCtsHolding(hWnd);
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isCtsHolding()}
     * @deprecated Use {@link #isCtsHolding()} instead.
     */
    @Deprecated
    public final boolean getCtsHolding() {
        return isCtsHolding();
    }

    /**
     * Gets the standard length of data bits per byte.
     *
     * @return Amount of data bits.
     */
    public final int getDataBits() {
        if (hWnd == 0) {
            return dataBits;
        }
        return NativeCode.getDataBits(hWnd);
    }

    /**
     * Sets the standard length of data bits per byte.
     *
     * @param value
     *            Amount of data bits.
     */
    public final void setDataBits(final int value) {
        boolean change;
        change = getDataBits() != value;
        if (change) {
            if (hWnd == 0) {
                dataBits = value;
            } else {
                NativeCode.setDataBits(hWnd, value);
            }
            notifyPropertyChanged("DataBits");
        }
    }

    /**
     * Gets the state of the Data Set Ready (DSR) signal.
     *
     * @return Is Data Set Ready set.
     */
    public final boolean isDsrHolding() {
        return NativeCode.getDsrHolding(hWnd);
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isDsrHolding()}
     * @deprecated Use {@link #isDsrHolding()} instead.
     */
    @Deprecated
    public final boolean getDsrHolding() {
        return isDsrHolding();
    }

    /**
     * Get is Data Terminal Ready (DTR) signal enabled.
     *
     * @return Is DTR enabled.
     */
    public final boolean isDtrEnable() {
        return NativeCode.getDtrEnable(hWnd);
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isDtrEnable()}
     * @deprecated Use {@link #isDtrEnable()} instead.
     */
    @Deprecated
    public final boolean getDtrEnable() {
        return isDtrEnable();
    }

    /**
     * Set is Data Terminal Ready (DTR) signal enabled.
     *
     * @param value
     *            Is DTR enabled.
     */
    public final void setDtrEnable(final boolean value) {
        boolean change;
        change = isDtrEnable() != value;
        NativeCode.setDtrEnable(hWnd, value);
        if (change) {
            notifyPropertyChanged("DtrEnable");
        }
    }

    /**
     * Gets the handshaking protocol for serial port transmission of data.
     *
     * @return Used handshake protocol.
     */
    public final Handshake getHandshake() {
        return Handshake.values()[NativeCode.getHandshake(hWnd)];
    }

    /**
     * Sets the handshaking protocol for serial port transmission of data.
     *
     * @param value
     *            Handshake protocol.
     */
    public final void setHandshake(final Handshake value) {
        boolean change;
        change = getHandshake() != value;
        if (change) {
            NativeCode.setHandshake(hWnd, value.ordinal());
            notifyPropertyChanged("Handshake");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final boolean isOpen() {
        return hWnd != 0;
    }

    /**
     * Gets the parity-checking protocol.
     *
     * @return Used parity.
     */
    public final Parity getParity() {
        if (hWnd == 0) {
            return parity;
        }
        return Parity.values()[NativeCode.getParity(hWnd)];
    }

    /**
     * Sets the parity-checking protocol.
     *
     * @param value
     *            Used parity.
     */
    public final void setParity(final Parity value) {
        boolean change;
        change = getParity() != value;
        if (change) {
            if (hWnd == 0) {
                parity = value;
            } else {
                NativeCode.setParity(hWnd, value.ordinal());
            }
            notifyPropertyChanged("Parity");
        }
    }

    /**
     * Gets the port for communications, including but not limited to all
     * available COM ports.
     *
     * @return Used serial port
     */
    public final String getPortName() {
        return portName;
    }

    /**
     * Sets the port for communications, including but not limited to all
     * available COM ports.
     *
     * @param value
     *            Used serial port.
     */
    public final void setPortName(final String value) {
        boolean change;
        change = !value.equals(portName);
        portName = value;
        if (change) {
            notifyPropertyChanged("PortName");
        }
    }

    /**
     * Gets the size of the serial port input buffer.
     *
     * @return Size of input buffer.
     */
    public final int getReadBufferSize() {
        return readBufferSize;
    }

    /**
     * Sets the size of the serial port input buffer.
     *
     * @param value
     *            Size of input buffer.
     */
    public final void setReadBufferSize(final int value) {
        boolean change;
        change = getReadBufferSize() != value;
        if (change) {
            readBufferSize = value;
            notifyPropertyChanged("ReadBufferSize");
        }
    }

    /**
     * Gets the number of milliseconds before a time-out occurs when a read
     * operation does not finish.
     *
     * @return Read timeout.
     */
    public final int getReadTimeout() {
        return readTimeout;
    }

    /**
     * Sets the number of milliseconds before a time-out occurs when a read
     * operation does not finish.
     *
     * @param value
     *            Read timeout.
     */
    public final void setReadTimeout(final int value) {
        boolean change = readTimeout != value;
        readTimeout = value;
        if (change) {
            notifyPropertyChanged("ReadTimeout");
        }
    }

    /**
     * Gets a value indicating whether the Request to Send (RTS) signal is
     * enabled during serial communication.
     *
     * @return Is RTS enabled.
     */
    public final boolean isRtsEnable() {
        return NativeCode.getRtsEnable(hWnd);
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isRtsEnable()}
     * @deprecated Use {@link #isRtsEnable()} instead.
     */
    @Deprecated
    public final boolean getRtsEnable() {
        return isRtsEnable();
    }

    /**
     * Sets a value indicating whether the Request to Send (RTS) signal is
     * enabled during serial communication.
     *
     * @param value
     *            Is RTS enabled.
     */
    public final void setRtsEnable(final boolean value) {
        boolean change;
        change = isRtsEnable() != value;
        NativeCode.setRtsEnable(hWnd, value);
        if (change) {
            notifyPropertyChanged("RtsEnable");
        }
    }

    /**
     * Gets the standard number of stop bits per byte.
     *
     * @return Used stop bits.
     */
    public final StopBits getStopBits() {
        if (hWnd == 0) {
            return stopBits;
        }
        return StopBits.values()[NativeCode.getStopBits(hWnd)];
    }

    /**
     * Sets the standard number of stop bits per byte.
     *
     * @param value
     *            Used stop bits.
     */
    public final void setStopBits(final StopBits value) {
        boolean change;
        change = getStopBits() != value;
        if (change) {
            if (hWnd == 0) {
                stopBits = value;
            } else {
                NativeCode.setStopBits(hWnd, value.ordinal());
            }
            notifyPropertyChanged("StopBits");
        }
    }

    /**
     * Gets the number of milliseconds before a time-out occurs when a write
     * operation does not finish.
     *
     * @return Used time out.
     */
    public final int getWriteTimeout() {
        return writeTimeout;
    }

    /**
     * Sets the number of milliseconds before a time-out occurs when a write
     * operation does not finish.
     *
     * @param value
     *            Used time out.
     */
    public final void setWriteTimeout(final int value) {
        boolean change = writeTimeout != value;
        if (change) {
            writeTimeout = value;
            notifyPropertyChanged("WriteTimeout");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getSettings() {
        StringBuilder sb = new StringBuilder();
        String nl = System.getProperty("line.separator");

        if (portName != null && !portName.isEmpty()) {
            sb.append("<Port>");
            sb.append(portName);
            sb.append("</Port>");
            sb.append(nl);
        }
        if (baudRate != BaudRate.BAUD_RATE_9600) {
            sb.append("<BaudRate>");
            sb.append(String.valueOf(baudRate.getValue()));
            sb.append("</BaudRate>");
            sb.append(nl);
        }
        if (stopBits != StopBits.ONE) {
            sb.append("<StopBits>");
            sb.append(String.valueOf(stopBits.ordinal()));
            sb.append("</StopBits>");
            sb.append(nl);
        }
        if (parity != Parity.NONE) {
            sb.append("<Parity>");
            sb.append(String.valueOf(parity.ordinal()));
            sb.append("</Parity>");
            sb.append(nl);
        }
        if (dataBits != DEFAULT_DATA_BITS) {
            sb.append("<DataBits>");
            sb.append(String.valueOf(dataBits));
            sb.append("</DataBits>");
            sb.append(nl);
        }
        return sb.toString();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setSettings(final String value) {
        // Reset to default values.
        portName = "";
        baudRate = BaudRate.BAUD_RATE_9600;
        stopBits = StopBits.ONE;
        parity = Parity.NONE;
        dataBits = DEFAULT_DATA_BITS;

        if (value != null && !value.isEmpty()) {
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                DocumentBuilder builder = factory.newDocumentBuilder();
                StringBuilder sb = new StringBuilder();
                if (value.startsWith("<?xml version=\"1.0\"?>")) {
                    sb.append(value);
                } else {
                    String nl = System.getProperty("line.separator");
                    sb.append("<?xml version=\"1.0\"?>\r\n");
                    sb.append(nl);
                    sb.append("<Net>");
                    sb.append(value);
                    sb.append(nl);
                    sb.append("</Net>");
                }
                InputSource is = new InputSource(new StringReader(sb.toString()));
                Document doc = builder.parse(is);
                doc.getDocumentElement().normalize();
                NodeList nList = doc.getChildNodes();
                if (nList.getLength() != 1) {
                    throw new IllegalArgumentException(GXMessages.get("InvalidXmlRoot"));
                }
                nList = nList.item(0).getChildNodes();
                for (int pos = 0; pos < nList.getLength(); ++pos) {
                    Node it = nList.item(pos);
                    if (it.getNodeType() == Node.ELEMENT_NODE) {
                        if ("Port".equalsIgnoreCase(it.getNodeName())) {
                            setPortName(it.getFirstChild().getNodeValue());
                        } else if ("BaudRate".equalsIgnoreCase(it.getNodeName())) {
                            setBaudRate(BaudRate.forValue(Integer.parseInt(it.getFirstChild().getNodeValue())));
                        } else if ("StopBits".equalsIgnoreCase(it.getNodeName())) {
                            setStopBits(StopBits.values()[Integer.parseInt(it.getFirstChild().getNodeValue())]);
                        } else if ("Parity".equalsIgnoreCase(it.getNodeName())) {
                            setParity(Parity.values()[Integer.parseInt(it.getFirstChild().getNodeValue())]);
                        } else if ("DataBits".equalsIgnoreCase(it.getNodeName())) {
                            setDataBits(Integer.parseInt(it.getFirstChild().getNodeValue()));
                        }
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void copy(final Object target) {
        GXSerial tmp = (GXSerial) target;
        setPortName(tmp.getPortName());
        setBaudRate(tmp.getBaudRate());
        setStopBits(tmp.getStopBits());
        setParity(tmp.getParity());
        setDataBits(tmp.getDataBits());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getName() {
        return getPortName();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getMediaType() {
        return "Serial";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void validate() {
        if (getPortName() == null || getPortName().length() == 0) {
            throw new RuntimeException(GXMessages.get("InvalidPortName"));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final Object getEop() {
        return eop;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setEop(final Object value) {
        eop = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getReceiveDelay() {
        return receiveDelay;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setReceiveDelay(final int value) {
        receiveDelay = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getAsyncWaitTime() {
        return asyncWaitTime;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setAsyncWaitTime(final int value) {
        asyncWaitTime = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getAsyncWaitHandle() {
        return null;
    }

    /** {@inheritDoc} */
    @Override
    public final CompletableFuture<Void> sendAsync(final byte[] data, final String receiver) {
        return executeWrite(() -> {
            sendTransport(data, receiver);
            return null;
        });
    }

    /**
     * Releases an owned native handle; package visibility permits driver-free regressions.
     * @param handle native port handle detached by close
     * @param token native cancellation token belonging to the same port
     */
    void closePort(final int handle, final long token) {
        NativeCode.closeSerialPort(handle, token);
    }

    /** {@inheritDoc} */
    @Override
    protected final String mediaMessage(final String key) {
        return GXMessages.get(key);
    }

    /**
     * @return whether the reader should poll for trailing bytes after a read
     */
    protected boolean collectTrailingBytes() {
        return true;
    }

    /** Handles raw bytes before framing, allowing modem protocols to own the buffer.
     * @param buffer current serial session
     * @param data received bytes
     */
    protected void onSerialData(final ReceiveBuffer buffer, final byte[] data) {
        acceptInput(buffer, this::getPortName, data);
    }

    /** Reports a driver read failure.
     * @param error read failure
     */
    protected void onSerialError(final RuntimeException error) {
        dispatchError(error);
    }

    /** Native reader bound to the port and buffer of one connection. */
    private final class GXSerialReceiver extends Thread {
        private final ReceiveBuffer buffer = syncBase;
        private final long handle;
        private final long token = closing;

        GXSerialReceiver(final long port) {
            super("GXSerial " + port);
            handle = port;
        }

        private void acceptInput(final byte[] data) {
            if (buffer == syncBase && !isInterrupted() && data.length != 0) {
                onSerialData(buffer, data);
            }
        }

        /**
         * Collects trailing bytes on chipsets supporting input counts.
         * @param first initial native read
         * @return combined data, or the initial read if polling is unsupported
         */
        private byte[] collect(final byte[] first) {
            try {
                if (NativeCode.getBytesToRead(handle) != 0) {
                    byte[] extra = NativeCode.read(handle, 1, token);
                    byte[] result = Arrays.copyOf(first, first.length + extra.length);
                    System.arraycopy(extra, 0, result, first.length, extra.length);
                    return result;
                }
            } catch (Exception ex) {
                // Some drivers do not implement input count queries.
            }
            return first;
        }

        /** Reads until interrupted or replaced by a newer session. */
        @Override
        public final void run() {
            while (!isInterrupted() && buffer == syncBase) {
                try {
                    byte[] data = NativeCode.read(handle, getReadTimeout(), token);
                    if (isInterrupted() || buffer != syncBase) {
                        if (data.length == 0 && buffer == syncBase) {
                            closing = 0;
                        }
                        break;
                    }
                    if (collectTrailingBytes()) {
                        Thread.sleep(getReceiveDelay());
                        data = collect(data);
                    }
                    if (data.length == 0) {
                        Thread.sleep(200);
                    } else {
                        acceptInput(data);
                    }
                } catch (InterruptedException ex) {
                    interrupt();
                    break;
                } catch (Exception ex) {
                    if (!isInterrupted() && buffer == syncBase) {
                        onSerialError(new RuntimeException(ex.getMessage(), ex));
                    }
                }
            }
        }
    }
}
