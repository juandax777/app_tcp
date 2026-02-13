package org.vinni.servidor.gui;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/**
 * Author: JUAN DAVID ROZO FERNANDEZ y HAROLD NICOLAS NEISA CHAVARRO
 */
public class PrincipalSrv extends javax.swing.JFrame {
    private final int PORT = 12345;
    private ServerSocket serverSocket;
    private int clienteContador = 0;

    private List<PrintWriter> clientesConectados = new ArrayList<>();

    public PrincipalSrv() {
        initComponents();
    }

    @SuppressWarnings("unchecked")
    private void initComponents() {
        this.setTitle("Servidor ...");

        bIniciar = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        mensajesTxt = new JTextArea();
        jScrollPane1 = new javax.swing.JScrollPane();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(null);

        bIniciar.setFont(new java.awt.Font("Segoe UI", 0, 18));
        bIniciar.setText("INICIAR SERVIDOR");
        bIniciar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bIniciarActionPerformed(evt);
            }
        });
        getContentPane().add(bIniciar);
        bIniciar.setBounds(100, 90, 250, 40);

        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 14));
        jLabel1.setForeground(new java.awt.Color(204, 0, 0));
        jLabel1.setText("SERVIDOR TCP : HOEL");
        getContentPane().add(jLabel1);
        jLabel1.setBounds(150, 10, 160, 17);

        mensajesTxt.setColumns(25);
        mensajesTxt.setRows(5);
        mensajesTxt.setEnabled(false);
        jScrollPane1.setViewportView(mensajesTxt);

        getContentPane().add(jScrollPane1);
        jScrollPane1.setBounds(20, 160, 410, 120);

        setSize(new java.awt.Dimension(491, 340));
        setLocationRelativeTo(null);
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new PrincipalSrv().setVisible(true);
            }
        });
    }

    private void bIniciarActionPerformed(java.awt.event.ActionEvent evt) {
        bIniciar.setEnabled(false);
        iniciarServidor();
    }

    private void iniciarServidor() {
        JOptionPane.showMessageDialog(this, "Iniciando servidor");
        new Thread(new Runnable() {
            public void run() {
                try {
                    InetAddress addr = InetAddress.getLocalHost();
                    serverSocket = new ServerSocket(PORT);
                    mensajesTxt.append("Servidor TCP en ejecución: " + addr + ", Puerto " + serverSocket.getLocalPort() + "\n");
                    mensajesTxt.append("Esperando clientes...\n");

                    while (true) {
                        Socket clientSocket = serverSocket.accept();
                        clienteContador++;
                        final int idCliente = clienteContador;
                        mensajesTxt.append(">>> Cliente #" + idCliente + " conectado\n");

                        new Thread(new Runnable() {
                            public void run() {
                                manejarCliente(clientSocket, idCliente);
                            }
                        }).start();
                    }
                } catch (IOException ex) {
                    ex.printStackTrace();
                    mensajesTxt.append("Error en el servidor: " + ex.getMessage() + "\n");
                }
            }
        }).start();
    }

    private void manejarCliente(Socket clientSocket, int idCliente) {
        PrintWriter out = null;
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            out = new PrintWriter(clientSocket.getOutputStream(), true);

            synchronized (clientesConectados) {
                clientesConectados.add(out);
            }

            enviarATodos("Servidor: Cliente #" + idCliente + " se ha conectado", null);

            String linea;
            while ((linea = in.readLine()) != null) {
                mensajesTxt.append("Cliente #" + idCliente + ": " + linea + "\n");
                enviarATodos("Cliente #" + idCliente + ": " + linea, out);
            }
        } catch (IOException ex) {
            mensajesTxt.append("Cliente #" + idCliente + " desconectado.\n");
        } finally {
            if (out != null) {
                synchronized (clientesConectados) {
                    clientesConectados.remove(out);
                }
                enviarATodos("Servidor: Cliente #" + idCliente + " se ha desconectado", null);
            }
            try {
                clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void enviarATodos(String mensaje, PrintWriter excluir) {
        synchronized (clientesConectados) {
            for (PrintWriter cliente : clientesConectados) {
                if (cliente != excluir) {
                    cliente.println(mensaje);
                }
            }
        }
    }

    // Variables declaration
    private javax.swing.JButton bIniciar;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JTextArea mensajesTxt;
    private javax.swing.JScrollPane jScrollPane1;
}