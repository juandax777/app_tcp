package org.vinni.servidor.gui;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.HashMap;
import java.util.Map;

/**
 * Author: JUAN DAVID ROZO FERNANDEZ y HAROLD NICOLAS NEISA CHAVARRO
 */
public class PrincipalSrv extends javax.swing.JFrame {
    private static final Object GLOBAL_LOCK = new Object();
    private static int clienteContadorGlobal = 0;
    private static final Map<String, Integer> tokenAIdGlobal = new HashMap<>();
    private static final Map<Integer, PrintWriter> clientesGlobales = new HashMap<>();

    private final int port;
    private final String nombreServidor;
    private final boolean gestionadoPorBalanceador;
    private ServerSocket serverSocket;
    private volatile boolean servidorActivo = false;
    private Thread hiloAceptacion;

    // Mapa: ID del cliente → su PrintWriter
    private final Map<Integer, PrintWriter> clientesConectados = new HashMap<>();
    private final Map<Integer, Socket> socketsConectados = new HashMap<>();

    public PrincipalSrv() {
        this("SERVIDOR TCP", 12345, false, false);
    }

    public PrincipalSrv(int numeroServidor, int puerto, boolean autoIniciar) {
        this("SERVIDOR #" + numeroServidor, puerto, true, autoIniciar);
    }

    private PrincipalSrv(String nombreServidor, int puerto, boolean gestionadoPorBalanceador, boolean autoIniciar) {
        this.nombreServidor = nombreServidor;
        this.port = puerto;
        this.gestionadoPorBalanceador = gestionadoPorBalanceador;
        initComponents();
        if (autoIniciar) {
            iniciarServidor();
        }
    }

    @SuppressWarnings("unchecked")
    private void initComponents() {
        this.setTitle(nombreServidor + " - Puerto " + port);

        bIniciar = new javax.swing.JButton();
        bApagar = new javax.swing.JButton();
        bReiniciar = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        jLabelEstado = new javax.swing.JLabel();
        mensajesTxt = new JTextArea();
        jScrollPane1 = new javax.swing.JScrollPane();

        setDefaultCloseOperation(gestionadoPorBalanceador
                ? javax.swing.WindowConstants.DISPOSE_ON_CLOSE
                : javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                detenerServidor();
            }
        });

        bIniciar.setFont(new java.awt.Font("Segoe UI", 0, 18));
        bIniciar.setText("INICIAR SERVIDOR");
        bIniciar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bIniciarActionPerformed(evt);
            }
        });
        getContentPane().add(bIniciar);
        bIniciar.setBounds(20, 90, 140, 40);

        bApagar.setFont(new java.awt.Font("Segoe UI", 0, 18));
        bApagar.setText("APAGAR");
        bApagar.setEnabled(false);
        bApagar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bApagarActionPerformed(evt);
            }
        });
        getContentPane().add(bApagar);
        bApagar.setBounds(170, 90, 120, 40);

        bReiniciar.setFont(new java.awt.Font("Segoe UI", 0, 18));
        bReiniciar.setText("REINICIAR");
        bReiniciar.setEnabled(false);
        bReiniciar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bReiniciarActionPerformed(evt);
            }
        });
        getContentPane().add(bReiniciar);
        bReiniciar.setBounds(300, 90, 130, 40);

        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 14));
        jLabel1.setForeground(new java.awt.Color(204, 0, 0));
        jLabel1.setText(nombreServidor + " (" + port + ")");
        getContentPane().add(jLabel1);
        jLabel1.setBounds(20, 10, 260, 17);

        jLabelEstado.setFont(new java.awt.Font("Verdana", 0, 12));
        jLabelEstado.setText(gestionadoPorBalanceador
                ? "Conectado al balanceador: SI"
                : "Modo standalone");
        getContentPane().add(jLabelEstado);
        jLabelEstado.setBounds(20, 35, 260, 16);

        mensajesTxt.setColumns(25);
        mensajesTxt.setRows(5);
        mensajesTxt.setEditable(false);
        mensajesTxt.setForeground(java.awt.Color.BLACK);
        mensajesTxt.setDisabledTextColor(java.awt.Color.BLACK);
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
        iniciarServidor();
    }

    private void bApagarActionPerformed(java.awt.event.ActionEvent evt) {
        detenerServidor();
    }

    private void bReiniciarActionPerformed(java.awt.event.ActionEvent evt) {
        new Thread(new Runnable() {
            public void run() {
                reiniciarServidor();
            }
        }).start();
    }

    private void iniciarServidor() {
        if (servidorActivo) {
            appendMensaje("El servidor ya esta en ejecucion.\n");
            return;
        }

        JOptionPane.showMessageDialog(this, "Iniciando servidor");
        servidorActivo = true;
        actualizarEstadoBotones();

        hiloAceptacion = new Thread(new Runnable() {
            public void run() {
                try {
                    InetAddress addr = InetAddress.getLocalHost();
                    serverSocket = new ServerSocket(port);
                    appendMensaje("Servidor TCP en ejecucion: " + addr + ", Puerto " + serverSocket.getLocalPort() + "\n");
                    appendMensaje("Esperando clientes...\n");

                    while (servidorActivo) {
                        Socket clientSocket = serverSocket.accept();
                        new Thread(new Runnable() {
                            public void run() {
                                manejarCliente(clientSocket);
                            }
                        }).start();
                    }
                } catch (SocketException ex) {
                    if (servidorActivo) {
                        appendMensaje("Error de red en el servidor: " + ex.getMessage() + "\n");
                    }
                } catch (IOException ex) {
                    ex.printStackTrace();
                    appendMensaje("Error en el servidor: " + ex.getMessage() + "\n");
                } finally {
                    servidorActivo = false;
                    actualizarEstadoBotones();
                }
            }
        });
        hiloAceptacion.start();
    }

    private void detenerServidor() {
        if (!servidorActivo && serverSocket == null) {
            appendMensaje("El servidor ya esta apagado.\n");
            actualizarEstadoBotones();
            return;
        }

        servidorActivo = false;

        synchronized (clientesConectados) {
            for (Map.Entry<Integer, PrintWriter> entry : clientesConectados.entrySet()) {
                entry.getValue().println("SERVER:MSG:Servidor apagado. Conexion finalizada.");
            }
        }

        synchronized (socketsConectados) {
            for (Socket socket : socketsConectados.values()) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
            socketsConectados.clear();
        }

        synchronized (clientesConectados) {
            clientesConectados.clear();
        }

        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ex) {
                appendMensaje("No se pudo cerrar el server socket: " + ex.getMessage() + "\n");
            }
        }
        serverSocket = null;
        appendMensaje("Servidor detenido.\n");
        actualizarEstadoBotones();
    }

    private void reiniciarServidor() {
        appendMensaje("Reiniciando servidor...\n");
        detenerServidor();
        iniciarServidor();
    }

    private void appendMensaje(String mensaje) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                mensajesTxt.append(mensaje);
            }
        });
    }

    private void actualizarEstadoBotones() {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                bIniciar.setEnabled(!servidorActivo);
                bApagar.setEnabled(servidorActivo);
                bReiniciar.setEnabled(servidorActivo);
            }
        });
    }

    private void manejarCliente(Socket clientSocket) {
        int idCliente = -1;
        PrintWriter out = null;
        boolean removerSesionActiva = false;
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            out = new PrintWriter(clientSocket.getOutputStream(), true);

            String primeraLinea = in.readLine();
            if (primeraLinea == null) {
                return;
            }

            String token = "legacy-" + System.nanoTime();
            int idSugerido = 0;
            String mensajePendiente = null;

            if (primeraLinea.startsWith("CLIENT:HELLO:")) {
                String[] partes = primeraLinea.split(":", 4);
                if (partes.length >= 3 && !partes[2].trim().isEmpty()) {
                    token = partes[2].trim();
                }
                if (partes.length == 4) {
                    try {
                        idSugerido = Integer.parseInt(partes[3]);
                    } catch (NumberFormatException ignored) {
                        idSugerido = 0;
                    }
                }
            } else {
                mensajePendiente = primeraLinea;
            }

            ClienteSesion sesion = resolverSesionCliente(token, idSugerido);
            idCliente = sesion.id;

            if (sesion.reconectado) {
                appendMensaje(">>> Cliente #" + idCliente + " reconecto\n");
            } else {
                appendMensaje(">>> Cliente #" + idCliente + " conectado\n");
            }

            // Agrega el cliente al mapa con su ID
            synchronized (clientesConectados) {
                clientesConectados.put(idCliente, out);
            }
            synchronized (socketsConectados) {
                socketsConectados.put(idCliente, clientSocket);
            }
            registrarClienteGlobal(idCliente, out);

            // Le envía su propio ID al cliente
            out.println("SERVER:ID:" + idCliente);
            out.println("SERVER:WELCOME:" + idCliente + ":" + (sesion.reconectado ? "RECONNECT" : "NEW"));

            // Notifica a todos los clientes conectados
            enviarListaClientes();
            if (sesion.reconectado) {
                enviarATodos("SERVER:MSG:Cliente #" + idCliente + " se ha reconectado", idCliente);
            } else {
                enviarATodos("SERVER:MSG:Cliente #" + idCliente + " se ha conectado", idCliente);
            }

            if (mensajePendiente != null) {
                procesarMensaje(mensajePendiente, idCliente);
            }

            String linea;
            while ((linea = in.readLine()) != null) {
                procesarMensaje(linea, idCliente);
            }
        } catch (IOException ex) {
            if (idCliente > 0) {
                appendMensaje("Cliente #" + idCliente + " desconectado.\n");
            }
        } finally {
            if (out != null && idCliente > 0) {
                synchronized (clientesConectados) {
                    PrintWriter actual = clientesConectados.get(idCliente);
                    if (actual == out) {
                        clientesConectados.remove(idCliente);
                        removerSesionActiva = true;
                    }
                }
                synchronized (socketsConectados) {
                    Socket actual = socketsConectados.get(idCliente);
                    if (actual == clientSocket) {
                        socketsConectados.remove(idCliente);
                    }
                }
                boolean removidoGlobal = quitarClienteGlobal(idCliente, out);
                if (removerSesionActiva || removidoGlobal) {
                    enviarListaClientes();
                    enviarATodos("SERVER:MSG:Cliente #" + idCliente + " se ha desconectado", idCliente);
                }
            }
            try {
                clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private synchronized ClienteSesion resolverSesionCliente(String token, int idSugerido) {
        synchronized (GLOBAL_LOCK) {
            Integer existente = tokenAIdGlobal.get(token);
            if (existente != null) {
                return new ClienteSesion(existente, true);
            }

            int idAsignado;
            if (idSugerido > 0 && !tokenAIdGlobal.containsValue(idSugerido)) {
                idAsignado = idSugerido;
                if (idAsignado > clienteContadorGlobal) {
                    clienteContadorGlobal = idAsignado;
                }
            } else {
                clienteContadorGlobal++;
                idAsignado = clienteContadorGlobal;
            }

            tokenAIdGlobal.put(token, idAsignado);
            return new ClienteSesion(idAsignado, false);
        }
    }

    private void registrarClienteGlobal(int idCliente, PrintWriter out) {
        synchronized (GLOBAL_LOCK) {
            clientesGlobales.put(idCliente, out);
        }
    }

    private boolean quitarClienteGlobal(int idCliente, PrintWriter out) {
        synchronized (GLOBAL_LOCK) {
            PrintWriter actual = clientesGlobales.get(idCliente);
            if (actual == out) {
                clientesGlobales.remove(idCliente);
                return true;
            }
            return false;
        }
    }

    public boolean estaActivo() {
        return servidorActivo;
    }

    public int getPuertoServidor() {
        return port;
    }

    public int getClientesActivos() {
        synchronized (clientesConectados) {
            return clientesConectados.size();
        }
    }

    private static class ClienteSesion {
        private final int id;
        private final boolean reconectado;

        private ClienteSesion(int id, boolean reconectado) {
            this.id = id;
            this.reconectado = reconectado;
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
            appendMensaje("Cliente #" + idRemitente + " (todos): " + contenido + "\n");
            enviarATodos("SERVER:MSG:Cliente #" + idRemitente + ": " + contenido, idRemitente);
        } else if (mensaje.startsWith("PRIVADO:")) {
            String[] partes = mensaje.split(":", 3);
            if (partes.length == 3) {
                int idDestino;
                try {
                    idDestino = Integer.parseInt(partes[1]);
                } catch (NumberFormatException ex) {
                    enviarPrivado(idRemitente, "SERVER:MSG:ID de destino invalido");
                    return;
                }
                String contenido = partes[2];
                appendMensaje("Cliente #" + idRemitente + " -> Cliente #" + idDestino + ": " + contenido + "\n");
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
        synchronized (GLOBAL_LOCK) {
            for (Integer id : clientesGlobales.keySet()) {
                lista.append(id).append(",");
            }
        }
        // Remueve la última coma
        if (lista.charAt(lista.length() - 1) == ',') {
            lista.deleteCharAt(lista.length() - 1);
        }

        synchronized (GLOBAL_LOCK) {
            for (PrintWriter cliente : clientesGlobales.values()) {
                cliente.println(lista.toString());
            }
        }
    }

    /**
     * Envía un mensaje a todos los clientes (menos al excluido)
     */
    private void enviarATodos(String mensaje, int excluirId) {
        synchronized (GLOBAL_LOCK) {
            for (Map.Entry<Integer, PrintWriter> entry : clientesGlobales.entrySet()) {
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
        synchronized (GLOBAL_LOCK) {
            PrintWriter destinatario = clientesGlobales.get(idDestino);
            if (destinatario != null) {
                destinatario.println(mensaje);
            }
        }
    }

    // Variables declaration
    private javax.swing.JButton bIniciar;
    private javax.swing.JButton bApagar;
    private javax.swing.JButton bReiniciar;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabelEstado;
    private javax.swing.JTextArea mensajesTxt;
    private javax.swing.JScrollPane jScrollPane1;
}