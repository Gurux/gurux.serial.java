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

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.DefaultListModel;
import javax.swing.JOptionPane;
import javax.swing.Timer;

import gurux.common.GXCommon;
import gurux.common.IGXMediaListener;
import gurux.common.MediaStateEventArgs;
import gurux.common.PropertyChangedEventArgs;
import gurux.common.ReceiveEventArgs;
import gurux.common.TraceEventArgs;
import gurux.common.enums.MediaState;
import gurux.serial.GXSerial;

/**
 * Gurux network example for Java.
 */
public class GuruxSerialExampleJava extends javax.swing.JFrame
        implements IGXMediaListener, ActionListener {
    /**
     * Serialization identifier retained for compatibility with existing saved objects.
     */
    private static final long serialVersionUID = 1L;

    /**
     * Swing timer used to refresh message statistics on the event dispatch thread.
     */
    Timer statisticTimer;

    /**
     * Transport owned by this example and released when the example closes.
     */
    GXSerial serial1 = new GXSerial();

    /**
     * Creates new form.
     */
    public GuruxSerialExampleJava() {
        initComponents();
        serial1.addListener(this);
        DefaultListModel<String> listModel = new DefaultListModel<String>();
        receivedTB.setModel(listModel);
        DefaultListModel<String> m =
                (DefaultListModel<String>) receivedTB.getModel();
        m.clear();
        onMediaStateChange(serial1, new MediaStateEventArgs(MediaState.CLOSED));
    }

    // @Override
    /**
     * {@inheritDoc}
     */
    public void onError(Object sender, Exception ex) {
        serial1.closeAsync();
        support.error(ex);
    }

    /**
     * {@inheritDoc}
     */
    public void onReceived(Object sender, ReceiveEventArgs e) {
        support.ui(() -> {
            try {
                DefaultListModel<String> m =
                        (DefaultListModel<String>) receivedTB.getModel();
                m.add(m.size(), GXCommon.bytesToHex((byte[]) e.getData()));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });
    }

    /*
     * Read statistics.
     */
    /**
     * {@inheritDoc}
     */
    public void actionPerformed(ActionEvent e) {
        this.receivedStat.setText(java.text.NumberFormat.getIntegerInstance().format(serial1.getBytesReceived()));
        this.sentStat.setText(java.text.NumberFormat.getIntegerInstance().format(serial1.getBytesSent()));
        serial1.resetByteCounters();
    }

    /**
     * {@inheritDoc}
     */
    public void onMediaStateChange(Object sender, MediaStateEventArgs e) {
        support.ui(() -> {
            try {
                boolean isOpen = e.getState() == MediaState.OPEN;
                // OpenBtm
                openBtn.setEnabled(!isOpen);
                // Close Btn.
                closeBtn.setEnabled(isOpen);
                // Send Btn.
                sendBtn.setEnabled(isOpen);
                sendTB.setEnabled(isOpen);
                if (isOpen) {
                    statisticTimer = new Timer(60000, this);
                    statisticTimer.setInitialDelay(1000);
                    statisticTimer.start();
                } else {
                    if (statisticTimer != null) {
                        statisticTimer.stop();
                        statisticTimer = null;
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });
    }

    // We do not use trace at the moment.
    /**
     * {@inheritDoc}
     */
    public void onTrace(Object sender, TraceEventArgs e) {

    }

    // We do not need notify if property is changed.
    /**
     * {@inheritDoc}
     */
    public void onPropertyChanged(Object sender, PropertyChangedEventArgs e) {

    }

    /**
     * Creates and arranges the window controls and registers their action listeners.
     */
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        openBtn = new javax.swing.JButton();
        sendTB = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        receivedTB = new javax.swing.JList<String>();
        closeBtn = new javax.swing.JButton();
        propertiesBtn = new javax.swing.JButton();
        sendBtn = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();
        sentStat = new javax.swing.JLabel();
        receivedStat = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        jLabel1.setText(GXExampleSupport.message("LabelReceived"));

        openBtn.setText(GXExampleSupport.message("LabelOpen"));
        openBtn.setName("openBtn"); // NOI18N
        openBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                openBtnActionPerformed(evt);
            }
        });

        jLabel2.setText(GXExampleSupport.message("LabelSend"));

        receivedTB.setModel(new javax.swing.AbstractListModel<String>() {
            /**
             * Serialization identifier retained for compatibility with existing saved objects.
             */
            private static final long serialVersionUID = 1L;
            /**
             * Initial empty list data used before the received message model is installed.
             */
            String[] strings = {};

            /**
             * {@inheritDoc}
             */
            public int getSize() {
                return strings.length;
            }

            /**
             * {@inheritDoc}
             */
            public String getElementAt(int i) {
                return strings[i];
            }
        });
        jScrollPane1.setViewportView(receivedTB);

        closeBtn.setText(GXExampleSupport.message("LabelClose"));
        closeBtn.setName(""); // NOI18N
        closeBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                closeBtnActionPerformed(evt);
            }
        });

        propertiesBtn.setText(GXExampleSupport.message("LabelProperties"));
        propertiesBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                propertiesBtnActionPerformed(evt);
            }
        });

        sendBtn.setText(GXExampleSupport.message("LabelSend"));
        sendBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                sendBtnActionPerformed(evt);
            }
        });

        jLabel3.setText(GXExampleSupport.message("LabelMessagestatisticsinlastminute"));

        sentStat.setText(GXExampleSupport.message("LabelSent"));

        receivedStat.setText(GXExampleSupport.message("LabelReceived"));

        javax.swing.GroupLayout layout =
                new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup().addContainerGap()
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel1)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                Short.MAX_VALUE)
                                        .addComponent(sendBtn))
                                .addGroup(layout
                                        .createSequentialGroup().addGroup(layout
                                                .createParallelGroup(
                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addGroup(layout
                                                        .createSequentialGroup()
                                                        .addComponent(sendTB)
                                                        .addGap(24, 24, 24))
                                                .addComponent(jScrollPane1,
                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                        289, Short.MAX_VALUE)
                                                .addGroup(
                                                        javax.swing.GroupLayout.Alignment.LEADING,
                                                        layout.createSequentialGroup()
                                                                .addGroup(layout
                                                                        .createParallelGroup(
                                                                                javax.swing.GroupLayout.Alignment.TRAILING)
                                                                        .addGroup(
                                                                                javax.swing.GroupLayout.Alignment.LEADING,
                                                                                layout.createParallelGroup(
                                                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                                                        .addGroup(
                                                                                                layout.createSequentialGroup()
                                                                                                        .addComponent(
                                                                                                                sentStat)
                                                                                                        .addGap(77,
                                                                                                                77,
                                                                                                                77)
                                                                                                        .addComponent(
                                                                                                                receivedStat))
                                                                                        .addComponent(
                                                                                                jLabel3))
                                                                        .addGroup(
                                                                                javax.swing.GroupLayout.Alignment.LEADING,
                                                                                layout.createSequentialGroup()
                                                                                        .addGap(10,
                                                                                                10,
                                                                                                10)
                                                                                        .addComponent(
                                                                                                jLabel2)))
                                                                .addPreferredGap(
                                                                        javax.swing.LayoutStyle.ComponentPlacement.RELATED,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        Short.MAX_VALUE)))
                                        .addGroup(layout
                                                .createParallelGroup(
                                                        javax.swing.GroupLayout.Alignment.LEADING)
                                                .addComponent(propertiesBtn,
                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addGroup(
                                                        javax.swing.GroupLayout.Alignment.TRAILING,
                                                        layout.createParallelGroup(
                                                                javax.swing.GroupLayout.Alignment.LEADING)
                                                                .addComponent(
                                                                        openBtn)
                                                                .addComponent(
                                                                        closeBtn)))))
                        .addContainerGap()));
        layout.setVerticalGroup(layout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup().addGap(14, 14, 14)
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel2)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(sendTB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                52,
                                                javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(9, 9, 9))
                                .addGroup(layout.createSequentialGroup()
                                        .addComponent(openBtn).addGap(5, 5, 5)
                                        .addComponent(closeBtn)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(propertiesBtn)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)))
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel1,
                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                .addComponent(sendBtn,
                                        javax.swing.GroupLayout.Alignment.TRAILING))
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jScrollPane1,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 97,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18).addComponent(jLabel3)
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(sentStat)
                                .addComponent(receivedStat))
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /*
     * Open Media
     */
    /**
     * Handles the open action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void openBtnActionPerformed(java.awt.event.ActionEvent evt) {
        openBtn.setEnabled(false);
        support.observe(serial1.openAsync(), () -> openBtn.setEnabled(!serial1.isOpen()));
    }// GEN-LAST:event_OpenBtnActionPerformed

    /*
     * Close Media.
     */
    /**
     * Handles the close action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void closeBtnActionPerformed(java.awt.event.ActionEvent evt) {
        support.observe(serial1.closeAsync(), () -> { });
    }// GEN-LAST:event_CloseBtnActionPerformed

    /*
     * Show media properties.
     */
    /**
     * Handles the properties action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void propertiesBtnActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_PropertiesBtnActionPerformed
        try {
            serial1.properties(this);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }// GEN-LAST:event_PropertiesBtnActionPerformed

    /*
     * Send new data.
     */
    /**
     * Handles the send action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void sendBtnActionPerformed(java.awt.event.ActionEvent evt) {
        support.observe(serial1.sendAsync(sendTB.getText().getBytes(java.nio.charset.StandardCharsets.UTF_8), null), () -> {});
    }// GEN-LAST:event_SendBtnActionPerformed

    /**
     * Starts the example application using the supplied command line options.
     *
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        // <editor-fold defaultstate="collapsed" desc=" Look and feel setting
        // code (optional) ">
        /*
         * If Nimbus (introduced in Java SE 6) is not available, stay with the
         * default look and feel. For details see
         * http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.
         * html
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager
                    .getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger
                    .getLogger(GuruxSerialExampleJava.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger
                    .getLogger(GuruxSerialExampleJava.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger
                    .getLogger(GuruxSerialExampleJava.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger
                    .getLogger(GuruxSerialExampleJava.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        }
        // </editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            /**
             * {@inheritDoc}
             */
            public void run() {
                new GuruxSerialExampleJava().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    /**
     * Button that invokes the close action.
     */
    private javax.swing.JButton closeBtn;
    /**
     * Button that invokes the open action.
     */
    private javax.swing.JButton openBtn;
    /**
     * Button that invokes the properties action.
     */
    private javax.swing.JButton propertiesBtn;
    /**
     * Label displaying the number of messages or bytes received during the interval.
     */
    private javax.swing.JLabel receivedStat;
    /**
     * Received messages displayed in arrival order.
     */
    private javax.swing.JList<String> receivedTB;
    /**
     * Button that invokes the send action.
     */
    private javax.swing.JButton sendBtn;
    /**
     * Text entered by the user for the outgoing message.
     */
    private javax.swing.JTextField sendTB;
    /**
     * Label displaying the number of messages or bytes sent during the interval.
     */
    private javax.swing.JLabel sentStat;
    /**
     * Label displaying the received data heading.
     */
    private javax.swing.JLabel jLabel1;
    /**
     * Label displaying the outgoing data heading.
     */
    private javax.swing.JLabel jLabel2;
    /**
     * Label displaying the statistics heading.
     */
    private javax.swing.JLabel jLabel3;
    /**
     * Scrollable viewport containing the received message list.
     */
    private javax.swing.JScrollPane jScrollPane1;
    // End of variables declaration//GEN-END:variables
    /** UI dispatch, message formatting and bounded background modem work owned by this window. */
    private final GXExampleSupport support = new GXExampleSupport(this);

    /**
     * Releases the transport asynchronously before disposing this window.
     * UI work is dispatched to the event dispatch thread.
     */
    @Override
    public void dispose() {
        serial1.closeAsync().whenComplete((result, failure) -> support.ui(() -> {
            support.close();
            super.dispose();
        }));
    }
}
