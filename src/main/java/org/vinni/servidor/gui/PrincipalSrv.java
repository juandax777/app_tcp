package org.vinni.servidor.gui;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

/**
 * Author: JUAN DAVID ROZO FERNANDEZ y HAROLD NICOLAS NEISA CHAVARRO
 */
public class PrincipalSrv extends javax.swing.JFrame {
    private final int PORT = 12345;
    private ServerSocket serverSocket;
    private int clienteContador = 0;

    // Mapa: ID del cliente → su PrintWriter
    private Map<Integer, PrintWriter> clientesConectados = new HashMap<>();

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

            // Agrega el cliente al mapa con su ID
            synchronized (clientesConectados) {
                clientesConectados.put(idCliente, out);
            }

            // Le envía su propio ID al cliente
            out.println("SERVER:ID:" + idCliente);

            // Notifica a todos los clientes conectados
            enviarListaClientes();
            enviarATodos("SERVER:MSG:Cliente #" + idCliente + " se ha conectado", idCliente);

            String linea;
            while ((linea = in.readLine()) != null) {
                procesarMensaje(linea, idCliente);
            }
        } catch (IOException ex) {
            mensajesTxt.append("Cliente #" + idCliente + " desconectado.\n");
        } finally {
            if (out != null) {
                synchronized (clientesConectados) {
                    clientesConectados.remove(idCliente);
                }
                enviarListaClientes();
                enviarATodos("SERVER:MSG:Cliente #" + idCliente + " se ha desconectado", idCliente);
            }
            try {
                clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * Procesa mensajes del cliente. Formato:
     * - "TODOS:mensaje" → broadcast
     * - "PRIVADO:idDestino:mensaje" → mensaje privado
     */
    private void procesarMensaje(String mensaje, int idRemitente) {
        if (mensaje.startsWith("TODOS:")) {
            String contenido = mensaje.substring(6);
            mensajesTxt.append("Cliente #" + idRemitente + " (todos): " + contenido + "\n");
            enviarATodos("SERVER:MSG:Cliente #" + idRemitente + ": " + contenido, idRemitente);
        } else if (mensaje.startsWith("PRIVADO:")) {
            String[] partes = mensaje.split(":", 3);
            if (partes.length == 3) {
                int idDestino = Integer.parseInt(partes[1]);
                String contenido = partes[2];
                mensajesTxt.append("Cliente #" + idRemitente + " → Cliente #" + idDestino + ": " + contenido + "\n");
                enviarPrivado(idDestino, "SERVER:PRIVATE:" + idRemitente + ":" + contenido);
                // Confirma al remitente
                enviarPrivado(idRemitente, "SERVER:PRIVATE:Tú → #" + idDestino + ":" + contenido);
            }
        }
    }

    /**
     * Envía la lista de clientes conectados a todos
     */
    private void enviarListaClientes() {
        StringBuilder lista = new StringBuilder("SERVER:LIST:");
        synchronized (clientesConectados) {
            for (Integer id : clientesConectados.keySet()) {
                lista.append(id).append(",");
            }
        }
        // Remueve la última coma
        if (lista.charAt(lista.length() - 1) == ',') {
            lista.deleteCharAt(lista.length() - 1);
        }

        synchronized (clientesConectados) {
            for (PrintWriter cliente : clientesConectados.values()) {
                cliente.println(lista.toString());
            }
        }
    }

    /**
     * Envía un mensaje a todos los clientes (menos al excluido)
     */
    private void enviarATodos(String mensaje, int excluirId) {
        synchronized (clientesConectados) {
            for (Map.Entry<Integer, PrintWriter> entry : clientesConectados.entrySet()) {
                if (entry.getKey() != excluirId) {
                    entry.getValue().println(mensaje);
                }
            }
        }
    }

    /**
     * Envía un mensaje privado a un cliente específico
     */
    private void enviarPrivado(int idDestino, String mensaje) {
        synchronized (clientesConectados) {
            PrintWriter destinatario = clientesConectados.get(idDestino);
            if (destinatario != null) {
                destinatario.println(mensaje);
            }
        }
    }

    // Variables declaration
    private javax.swing.JButton bIniciar;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JTextArea mensajesTxt;
    private javax.swing.JScrollPane jScrollPane1;
}