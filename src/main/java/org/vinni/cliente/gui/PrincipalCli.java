package org.vinni.cliente.gui;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Author: JUAN DAVID ROZO FERNANDEZ y HAROLD NICOLAS NEISA CHAVARRO
 */
public class PrincipalCli extends javax.swing.JFrame {

    private final int PORT = 12345;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    private static int contadorClientes = 0;
    private int miNumero;

    public PrincipalCli() {
        contadorClientes++;
        miNumero = contadorClientes;
        initComponents();
    }

    @SuppressWarnings("unchecked")
    private void initComponents() {
        this.setTitle("Cliente #" + miNumero);

        bConectar = new javax.swing.JButton();
        bNuevoCliente = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        mensajesTxt = new javax.swing.JTextArea();
        mensajeTxt = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        btEnviar = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        getContentPane().setLayout(null);

        bConectar.setFont(new java.awt.Font("Segoe UI", 0, 14));
        bConectar.setText("CONECTAR CON SERVIDOR");
        bConectar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bConectarActionPerformed(evt);
            }
        });
        getContentPane().add(bConectar);
        bConectar.setBounds(20, 40, 210, 40);

        bNuevoCliente.setFont(new java.awt.Font("Segoe UI", 0, 14));
        bNuevoCliente.setText("NUEVO CLIENTE");
        bNuevoCliente.setBackground(new java.awt.Color(0, 153, 51));
        bNuevoCliente.setForeground(java.awt.Color.WHITE);
        bNuevoCliente.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bNuevoClienteActionPerformed(evt);
            }
        });
        getContentPane().add(bNuevoCliente);
        bNuevoCliente.setBounds(260, 40, 190, 40);

        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 14));
        jLabel1.setForeground(new java.awt.Color(204, 0, 0));
        jLabel1.setText("CLIENTE TCP #" + miNumero);
        getContentPane().add(jLabel1);
        jLabel1.setBounds(170, 10, 250, 17);

        jLabel2.setFont(new java.awt.Font("Verdana", 0, 14));
        jLabel2.setText("Mensaje:");
        getContentPane().add(jLabel2);
        jLabel2.setBounds(20, 90, 120, 30);

        mensajeTxt.setFont(new java.awt.Font("Verdana", 0, 14));
        getContentPane().add(mensajeTxt);
        mensajeTxt.setBounds(40, 120, 350, 30);

        btEnviar.setFont(new java.awt.Font("Verdana", 0, 14));
        btEnviar.setText("Enviar");
        btEnviar.setEnabled(false);
        btEnviar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btEnviarActionPerformed(evt);
            }
        });
        getContentPane().add(btEnviar);
        btEnviar.setBounds(327, 160, 120, 27);

        mensajesTxt.setColumns(20);
        mensajesTxt.setRows(5);
        mensajesTxt.setEnabled(false);
        jScrollPane1.setViewportView(mensajesTxt);
        getContentPane().add(jScrollPane1);
        jScrollPane1.setBounds(30, 200, 410, 110);

        setSize(new java.awt.Dimension(491, 370));
        setLocationRelativeTo(null);
    }

    private void bConectarActionPerformed(java.awt.event.ActionEvent evt) {
        conectar();
    }

    private void btEnviarActionPerformed(java.awt.event.ActionEvent evt) {
        this.enviarMensaje();
    }

    private void bNuevoClienteActionPerformed(java.awt.event.ActionEvent evt) {
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new PrincipalCli().setVisible(true);
            }
        });
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new PrincipalCli().setVisible(true);
            }
        });
    }

    // Variables declaration
    private javax.swing.JButton bConectar;
    private javax.swing.JButton bNuevoCliente;
    private javax.swing.JButton btEnviar;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextArea mensajesTxt;
    private JTextField mensajeTxt;

    private void conectar() {
        try {
            if (socket == null || socket.isClosed()) {
                socket = new Socket("localhost", PORT);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                btEnviar.setEnabled(true);
                bConectar.setEnabled(false);
                mensajesTxt.append("Conectado al servidor.\n");

                new Thread(new Runnable() {
                    public void run() {
                        try {
                            String fromServer;
                            while ((fromServer = in.readLine()) != null) {
                                mensajesTxt.append(fromServer + "\n");
                            }
                        } catch (IOException ex) {
                            mensajesTxt.append("Conexión con el servidor perdida.\n");
                        }
                    }
                }).start();
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo conectar al servidor.\nAsegúrate de que el servidor esté en ejecución.",
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void enviarMensaje() {
        if (out != null && !mensajeTxt.getText().isEmpty()) {
            String mensaje = mensajeTxt.getText();
            out.println(mensaje);
            mensajesTxt.append("Yo: " + mensaje + "\n");
            mensajeTxt.setText("");
        }
    }
}