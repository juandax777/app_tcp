package org.vinni.servidor.gui;

import javax.swing.*;
import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Author: Vinni
 * Mejorado: Servidor TCP con soporte para transferencia de archivos y múltiples clientes
 */
public class PrincipalSrv extends javax.swing.JFrame {
    private final int PORT = 12345;
    private ServerSocket serverSocket;
    private JTextArea mensajesTxt;
    private volatile boolean servidorActivo = false;
    private List<ClientHandler> clientesConectados = Collections.synchronizedList(new ArrayList<>());
    private File carpetaDescargas;

    public PrincipalSrv() {
        initComponents();
        crearCarpetaDescargas();
    }

    private void crearCarpetaDescargas() {
        carpetaDescargas = new File("archivos_recibidos");
        if (!carpetaDescargas.exists()) {
            if (carpetaDescargas.mkdir()) {
                log("📁 Carpeta de descargas creada: " + carpetaDescargas.getAbsolutePath());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void initComponents() {
        this.setTitle("Servidor TCP - Transferencia de Archivos");

        bIniciar = new javax.swing.JButton();
        bDetener = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        clientesLabel = new javax.swing.JLabel();
        mensajesTxt = new JTextArea();
        jScrollPane1 = new javax.swing.JScrollPane();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(null);

        bIniciar.setFont(new java.awt.Font("Segoe UI", 0, 18));
        bIniciar.setText("INICIAR SERVIDOR");
        bIniciar.setBackground(new java.awt.Color(0, 153, 102));
        bIniciar.setForeground(java.awt.Color.WHITE);
        bIniciar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bIniciarActionPerformed(evt);
            }
        });
        getContentPane().add(bIniciar);
        bIniciar.setBounds(50, 60, 180, 40);

        bDetener = new javax.swing.JButton();
        bDetener.setFont(new java.awt.Font("Segoe UI", 0, 18));
        bDetener.setText("DETENER SERVIDOR");
        bDetener.setBackground(new java.awt.Color(204, 0, 0));
        bDetener.setForeground(java.awt.Color.WHITE);
        bDetener.setEnabled(false);
        bDetener.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bDetenerActionPerformed(evt);
            }
        });
        getContentPane().add(bDetener);
        bDetener.setBounds(260, 60, 180, 40);

        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 14));
        jLabel1.setForeground(new java.awt.Color(204, 0, 0));
        jLabel1.setText("SERVIDOR TCP : TRANSFERENCIA DE ARCHIVOS");
        getContentPane().add(jLabel1);
        jLabel1.setBounds(60, 10, 380, 17);

        jLabel2.setFont(new java.awt.Font("Verdana", 0, 12));
        jLabel2.setText("Clientes conectados:");
        getContentPane().add(jLabel2);
        jLabel2.setBounds(20, 120, 150, 20);

        clientesLabel.setFont(new java.awt.Font("Verdana", 1, 14));
        clientesLabel.setForeground(new java.awt.Color(0, 102, 204));
        clientesLabel.setText("0");
        getContentPane().add(clientesLabel);
        clientesLabel.setBounds(200, 120, 50, 20);

        mensajesTxt.setColumns(25);
        mensajesTxt.setRows(5);
        mensajesTxt.setEditable(false);
        mensajesTxt.setLineWrap(true);
        mensajesTxt.setWrapStyleWord(true);
        jScrollPane1.setViewportView(mensajesTxt);
        getContentPane().add(jScrollPane1);
        jScrollPane1.setBounds(20, 150, 420, 220);

        setSize(new java.awt.Dimension(491, 420));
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

    private void bDetenerActionPerformed(java.awt.event.ActionEvent evt) {
        detenerServidor();
    }

    private void iniciarServidor() {
        if (servidorActivo) {
            JOptionPane.showMessageDialog(this, "El servidor ya está en ejecución");
            return;
        }

        bIniciar.setEnabled(false);
        bDetener.setEnabled(true);

        new Thread(() -> {
            try {
                InetAddress addr = InetAddress.getLocalHost();
                serverSocket = new ServerSocket(PORT);
                servidorActivo = true;

                log("✅ Servidor iniciado en: " + addr.getHostAddress() + ":" + PORT);
                log("⏳ Esperando conexiones...\n");

                while (servidorActivo) {
                    try {
                        Socket clientSocket = serverSocket.accept();
                        log("🔗 Nuevo cliente conectado: " + clientSocket.getInetAddress().getHostAddress());

                        ClientHandler handler = new ClientHandler(clientSocket, this);
                        clientesConectados.add(handler);
                        actualizarContadorClientes();

                        new Thread(handler).start();
                    } catch (IOException e) {
                        if (servidorActivo) {
                            log("❌ Error aceptando cliente: " + e.getMessage());
                        }
                    }
                }
            } catch (IOException e) {
                log("❌ Error en el servidor: " + e.getMessage());
                servidorActivo = false;
            }
        }).start();
    }

    private void detenerServidor() {
        servidorActivo = false;
        bIniciar.setEnabled(true);
        bDetener.setEnabled(false);

        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            for (ClientHandler cliente : clientesConectados) {
                cliente.cerrar();
            }
            clientesConectados.clear();
            actualizarContadorClientes();
            log("⛔ Servidor detenido\n");
        } catch (IOException e) {
            log("❌ Error deteniendo servidor: " + e.getMessage());
        }
    }

    public synchronized void log(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
            mensajesTxt.append("[" + timestamp + "] " + mensaje + "\n");
            mensajesTxt.setCaretPosition(mensajesTxt.getDocument().getLength());
        });
    }

    private void actualizarContadorClientes() {
        SwingUtilities.invokeLater(() -> {
            clientesLabel.setText(String.valueOf(clientesConectados.size()));
        });
    }

    public void eliminarCliente(ClientHandler cliente) {
        clientesConectados.remove(cliente);
        actualizarContadorClientes();
        log("🔌 Cliente desconectado. Total: " + clientesConectados.size());
    }

    public void reenviarArchivoATodos(String nombreArchivo, File archivo, String cliente) {
        log("📤 Reenviando " + nombreArchivo + " a todos los clientes...");
        for (ClientHandler c : clientesConectados) {
            try {
                c.enviarArchivo(nombreArchivo, archivo);
            } catch (IOException e) {
                log("❌ Error reenviando a cliente: " + e.getMessage());
            }
        }
    }

    public void reenviarMensajeATodos(String remitente, String mensaje) {
        log("💬 Reenviando mensaje de " + remitente + " a todos los clientes");
        String mensajeFinal = remitente + ": " + mensaje;
        for (ClientHandler cliente : clientesConectados) {
            cliente.enviarMensaje(mensajeFinal);
        }
    }

    // Variables declaration
    private javax.swing.JButton bIniciar;
    private javax.swing.JButton bDetener;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel clientesLabel;
    private javax.swing.JScrollPane jScrollPane1;
}

/**
 * Clase para manejar cada cliente conectado
 */
class ClientHandler implements Runnable {
    private Socket socket;
    private PrincipalSrv servidor;
    private DataInputStream dis;
    private PrintWriter out;
    private String clienteID;
    private boolean conectado = true;

    public ClientHandler(Socket socket, PrincipalSrv servidor) {
        this.socket = socket;
        this.servidor = servidor;
        this.clienteID = "Cliente_" + socket.getInetAddress().getHostAddress() + "_" + System.nanoTime();
    }

    @Override
    public void run() {
        try {
            dis = new DataInputStream(socket.getInputStream());
            out = new PrintWriter(socket.getOutputStream(), true);

            while (conectado && !socket.isClosed()) {
                try {
                    String tipoMensaje = dis.readUTF();

                    if (tipoMensaje.equals("MENSAJE")) {
                        String mensaje = dis.readUTF();
                        servidor.log("📨 " + clienteID + ": " + mensaje);
                        servidor.reenviarMensajeATodos(clienteID, mensaje);

                    } else if (tipoMensaje.equals("ARCHIVO")) {
                        String nombreArchivo = dis.readUTF();
                        long tamaño = dis.readLong();

                        if (!validarArchivo(nombreArchivo, tamaño)) {
                            servidor.log("❌ Archivo rechazado: " + nombreArchivo);
                            out.println("Archivo rechazado por el servidor");
                            continue;
                        }

                        File archivoGuardado = new File("archivos_recibidos", nombreArchivo);
                        FileOutputStream fos = new FileOutputStream(archivoGuardado);

                        byte[] buffer = new byte[4096];
                        long bytesRecibidos = 0;
                        int bytesLeídos;

                        while (bytesRecibidos < tamaño &&
                                (bytesLeídos = dis.read(buffer, 0,
                                        (int)Math.min(buffer.length, tamaño - bytesRecibidos))) > 0) {
                            fos.write(buffer, 0, bytesLeídos);
                            bytesRecibidos += bytesLeídos;
                        }

                        fos.close();

                        servidor.log("✅ Archivo recibido: " + nombreArchivo +
                                " (" + (tamaño / 1024) + "KB) de " + clienteID);
                        out.println("Archivo recibido: " + nombreArchivo);

                        servidor.reenviarArchivoATodos(nombreArchivo, archivoGuardado, clienteID);

                    } else {
                        servidor.log("⚠️  Tipo de mensaje desconocido: " + tipoMensaje);
                    }

                } catch (EOFException e) {
                    conectado = false;
                } catch (IOException e) {
                    servidor.log("❌ Error comunicando con " + clienteID + ": " + e.getMessage());
                    conectado = false;
                }
            }

        } catch (IOException e) {
            servidor.log("❌ Error en ClientHandler: " + e.getMessage());
        } finally {
            cerrar();
        }
    }

    private boolean validarArchivo(String nombre, long tamaño) {
        String nombreBajo = nombre.toLowerCase();
        if (nombreBajo.endsWith(".exe") ||
                nombreBajo.endsWith(".wat") ||
                nombreBajo.endsWith(".bat") ||
                nombreBajo.endsWith(".bar")) {
            return false;
        }

        long MIN_SIZE = 1024;
        long MAX_SIZE = 5 * 1024 * 1024;
        return (tamaño >= MIN_SIZE && tamaño <= MAX_SIZE);
    }

    public void enviarMensaje(String mensaje) {
        try {
            out.println(mensaje);
        } catch (Exception e) {
            servidor.log("❌ Error enviando mensaje a " + clienteID);
        }
    }

    public void enviarArchivo(String nombreArchivo, File archivo) throws IOException {
        DataOutputStream dos = new DataOutputStream(socket.getOutputStream());

        dos.writeUTF("ARCHIVO");
        dos.writeUTF(nombreArchivo);
        dos.writeLong(archivo.length());

        FileInputStream fis = new FileInputStream(archivo);
        byte[] buffer = new byte[4096];
        int bytesLeídos;

        while ((bytesLeídos = fis.read(buffer)) > 0) {
            dos.write(buffer, 0, bytesLeídos);
        }
        dos.flush();
        fis.close();
    }

    public void cerrar() {
        conectado = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            servidor.log("❌ Error cerrando socket: " + e.getMessage());
        }
        servidor.eliminarCliente(this);
    }
}