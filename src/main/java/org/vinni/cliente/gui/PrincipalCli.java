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
    private int miIdServidor; // ID asignado por el servidor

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
        jLabel3 = new javax.swing.JLabel();
        btEnviar = new javax.swing.JButton();
        comboDestinatario = new javax.swing.JComboBox<>();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        getContentPane().setLayout(null);

        bConectar.setFont(new java.awt.Font("Segoe UI", 0, 14));
        bConectar.setText("CONECTAR");
        bConectar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bConectarActionPerformed(evt);
            }
        });
        getContentPane().add(bConectar);
        bConectar.setBounds(20, 40, 130, 40);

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
        bNuevoCliente.setBounds(170, 40, 170, 40);

        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 14));
        jLabel1.setForeground(new java.awt.Color(204, 0, 0));
        jLabel1.setText("CLIENTE TCP #" + miNumero);
        getContentPane().add(jLabel1);
        jLabel1.setBounds(170, 10, 250, 17);

        jLabel2.setFont(new java.awt.Font("Verdana", 0, 12));
        jLabel2.setText("Mensaje:");
        getContentPane().add(jLabel2);
        jLabel2.setBounds(20, 120, 80, 20);

        jLabel3.setFont(new java.awt.Font("Verdana", 0, 12));
        jLabel3.setText("Enviar a:");
        getContentPane().add(jLabel3);
        jLabel3.setBounds(20, 90, 80, 20);

        mensajeTxt.setFont(new java.awt.Font("Verdana", 0, 14));
        getContentPane().add(mensajeTxt);
        mensajeTxt.setBounds(100, 117, 290, 30);

        comboDestinatario.setFont(new java.awt.Font("Verdana", 0, 12));
        comboDestinatario.setModel(new DefaultComboBoxModel<>(new String[]{"Todos"}));
        comboDestinatario.setEnabled(false);
        getContentPane().add(comboDestinatario);
        comboDestinatario.setBounds(100, 87, 150, 25);

        btEnviar.setFont(new java.awt.Font("Verdana", 0, 14));
        btEnviar.setText("Enviar");
        btEnviar.setEnabled(false);
        btEnviar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btEnviarActionPerformed(evt);
            }
        });
        getContentPane().add(btEnviar);
        btEnviar.setBounds(270, 155, 120, 27);

        mensajesTxt.setColumns(20);
        mensajesTxt.setRows(5);
        mensajesTxt.setEnabled(false);
        jScrollPane1.setViewportView(mensajesTxt);
        getContentPane().add(jScrollPane1);
        jScrollPane1.setBounds(20, 195, 420, 140);

        setSize(new java.awt.Dimension(480, 390));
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
    private javax.swing.JLabel jLabel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextArea mensajesTxt;
    private javax.swing.JTextField mensajeTxt;
    private javax.swing.JComboBox<String> comboDestinatario;

    private void conectar() {
        try {
            if (socket == null || socket.isClosed()) {
                socket = new Socket("localhost", PORT);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                btEnviar.setEnabled(true);
                comboDestinatario.setEnabled(true);
                bConectar.setEnabled(false);
                mensajesTxt.append("Conectado al servidor.\n");

                new Thread(new Runnable() {
                    public void run() {
                        try {
                            String fromServer;
                            while ((fromServer = in.readLine()) != null) {
                                procesarMensajeServidor(fromServer);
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

    /**
     * Procesa los mensajes del servidor según su tipo
     */
    private void procesarMensajeServidor(String mensaje) {
        if (mensaje.startsWith("SERVER:ID:")) {
            // El servidor asigna mi ID
            miIdServidor = Integer.parseInt(mensaje.substring(10));
            this.setTitle("Cliente #" + miNumero + " (ID Servidor: #" + miIdServidor + ")");
        } else if (mensaje.startsWith("SERVER:LIST:")) {
            // Actualiza la lista de clientes en el combo
            actualizarListaClientes(mensaje.substring(12));
        } else if (mensaje.startsWith("SERVER:MSG:")) {
            // Mensaje público
            mensajesTxt.append(mensaje.substring(11) + "\n");
        } else if (mensaje.startsWith("SERVER:PRIVATE:")) {
            // Mensaje privado
            String contenido = mensaje.substring(15);
            mensajesTxt.append("[PRIVADO] " + contenido + "\n");
        } else {
            mensajesTxt.append(mensaje + "\n");
        }
    }

    /**
     * Actualiza el combo con la lista de clientes conectados
     */
    private void actualizarListaClientes(String lista) {
        comboDestinatario.removeAllItems();
        comboDestinatario.addItem("Todos");

        if (!lista.isEmpty()) {
            String[] ids = lista.split(",");
            for (String id : ids) {
                int clienteId = Integer.parseInt(id.trim());
                if (clienteId != miIdServidor) {
                    comboDestinatario.addItem("Cliente #" + clienteId);
                }
            }
        }
    }

    private void enviarMensaje() {
        if (out != null && !mensajeTxt.getText().isEmpty()) {
            String mensaje = mensajeTxt.getText();
            String destino = (String) comboDestinatario.getSelectedItem();

            if (destino.equals("Todos")) {
                out.println("TODOS:" + mensaje);
                mensajesTxt.append("Yo (a todos): " + mensaje + "\n");
            } else {
                // Extrae el ID del texto "Cliente #X"
                String idStr = destino.replace("Cliente #", "");
                out.println("PRIVADO:" + idStr + ":" + mensaje);
                // El servidor confirmará el envío
            }

            mensajeTxt.setText("");
        }
    }
}