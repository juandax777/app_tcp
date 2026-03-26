package org.vinni.cliente.gui;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.UUID;

/**
 * Author: JUAN DAVID ROZO FERNANDEZ y HAROLD NICOLAS NEISA CHAVARRO
 */
public class PrincipalCli extends javax.swing.JFrame {

    private static final String HOST_BALANCEADOR = "localhost";
    private static final int PORT_BALANCEADOR = 9090;
    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int RETRY_DELAY_MS = 2000;
    private static final int MAX_RETRIES = 5;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile boolean conectado = false;
    private volatile boolean conectando = false;
    private volatile boolean stopRequested = false;
    private Thread hiloReintentos;
    private final String clientToken;

    private static int contadorClientes = 0;
    private int miNumero;
    private int miIdServidor; // ID asignado por el servidor

    public PrincipalCli() {
        contadorClientes++;
        miNumero = contadorClientes;
        clientToken = UUID.randomUUID().toString();
        initComponents();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopRequested = true;
                cerrarConexion();
            }
        });
        iniciarAutoConexion();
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
        mensajesTxt.setEditable(false);
        mensajesTxt.setBackground(java.awt.Color.WHITE);
        mensajesTxt.setForeground(java.awt.Color.BLACK);
        mensajesTxt.setCaretColor(java.awt.Color.BLACK);
        mensajesTxt.setSelectionColor(new java.awt.Color(210, 210, 210));
        mensajesTxt.setDisabledTextColor(java.awt.Color.BLACK);
        jScrollPane1.setViewportView(mensajesTxt);
        getContentPane().add(jScrollPane1);
        jScrollPane1.setBounds(20, 195, 420, 140);

        setSize(new java.awt.Dimension(480, 390));
        setLocationRelativeTo(null);
    }

    private void bConectarActionPerformed(java.awt.event.ActionEvent evt) {
        iniciarAutoConexion();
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
        iniciarAutoConexion();
    }

    private synchronized void iniciarAutoConexion() {
        if (stopRequested || conectado || conectando) {
            return;
        }

        conectando = true;
        actualizarEstadoConexion();

        hiloReintentos = new Thread(new Runnable() {
            public void run() {
                int intento = 0;
                while (!stopRequested && !conectado && intento < MAX_RETRIES) {
                    intento++;
                    appendMensaje("Intento de conexion #" + intento + " de " + MAX_RETRIES + "...\n");

                    Socket nuevoSocket = new Socket();
                    try {
                        InetSocketAddress destinoWorker = solicitarRedireccionAlBalanceador();
                        nuevoSocket.connect(destinoWorker, CONNECT_TIMEOUT_MS);
                        synchronized (PrincipalCli.this) {
                            socket = nuevoSocket;
                            out = new PrintWriter(socket.getOutputStream(), true);
                            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                            out.println("CLIENT:HELLO:" + clientToken + ":" + (miIdServidor > 0 ? miIdServidor : 0));
                            conectado = true;
                            conectando = false;
                        }

                        appendMensaje("Conectado al servidor.\n");
                        actualizarEstadoConexion();
                        iniciarEscuchaServidor();
                        return;
                    } catch (IOException ex) {
                        try {
                            nuevoSocket.close();
                        } catch (IOException ignored) {
                        }
                        if (intento < MAX_RETRIES) {
                            appendMensaje("No se pudo conectar. Reintentando en " + (RETRY_DELAY_MS / 1000) + "s...\n");
                        }
                    }

                    if (intento < MAX_RETRIES) {
                        try {
                            Thread.sleep(RETRY_DELAY_MS);
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }

                if (!stopRequested && !conectado && intento >= MAX_RETRIES) {
                    appendMensaje("No se logro conectar tras " + MAX_RETRIES + " intentos. Presiona CONECTAR para intentar de nuevo.\n");
                }

                synchronized (PrincipalCli.this) {
                    conectando = false;
                }
                actualizarEstadoConexion();
            }
        }, "cli-reintentos-" + miNumero);
        hiloReintentos.setDaemon(true);
        hiloReintentos.start();
    }

    private InetSocketAddress solicitarRedireccionAlBalanceador() throws IOException {
        try (Socket socketLb = new Socket()) {
            socketLb.connect(new InetSocketAddress(HOST_BALANCEADOR, PORT_BALANCEADOR), CONNECT_TIMEOUT_MS);
            BufferedReader inLb = new BufferedReader(new InputStreamReader(socketLb.getInputStream()));
            PrintWriter outLb = new PrintWriter(socketLb.getOutputStream(), true);

            outLb.println("CLIENT:HELLO:" + clientToken + ":" + (miIdServidor > 0 ? miIdServidor : 0));
            String respuesta = inLb.readLine();

            if (respuesta == null || !respuesta.startsWith("LB:REDIRECT:")) {
                throw new IOException("Balanceador sin workers disponibles");
            }

            String[] partes = respuesta.split(":", 4);
            if (partes.length < 4) {
                throw new IOException("Respuesta invalida del balanceador");
            }

            String hostWorker = partes[2];
            int portWorker;
            try {
                portWorker = Integer.parseInt(partes[3]);
            } catch (NumberFormatException ex) {
                throw new IOException("Puerto invalido entregado por balanceador");
            }

            appendMensaje("Balanceador asigno worker en " + hostWorker + ":" + portWorker + "\n");
            return new InetSocketAddress(hostWorker, portWorker);
        }
    }

    private void iniciarEscuchaServidor() {
        Thread escucha = new Thread(new Runnable() {
            public void run() {
                try {
                    String fromServer;
                    while (!stopRequested && (fromServer = in.readLine()) != null) {
                        procesarMensajeServidor(fromServer);
                    }
                } catch (IOException ex) {
                    if (!stopRequested) {
                        appendMensaje("Conexion con el servidor perdida.\n");
                    }
                } finally {
                    cerrarConexion();
                    if (!stopRequested) {
                        appendMensaje("Reintentando conexion automatica...\n");
                        iniciarAutoConexion();
                    }
                }
            }
        }, "cli-escucha-" + miNumero);
        escucha.setDaemon(true);
        escucha.start();
    }

    private synchronized void cerrarConexion() {
        conectado = false;

        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }

        socket = null;
        out = null;
        in = null;
        actualizarEstadoConexion();
    }

    private void appendMensaje(String mensaje) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                mensajesTxt.append(mensaje);
            }
        });
    }

    private void actualizarEstadoConexion() {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                btEnviar.setEnabled(conectado);
                comboDestinatario.setEnabled(conectado);
                bConectar.setEnabled(!conectado && !conectando);
            }
        });
    }

    /**
     * Procesa los mensajes del servidor según su tipo
     */
    private void procesarMensajeServidor(String mensaje) {
        if (mensaje.startsWith("SERVER:ID:")) {
            // El servidor asigna mi ID
            miIdServidor = Integer.parseInt(mensaje.substring(10));
            SwingUtilities.invokeLater(new Runnable() {
                public void run() {
                    setTitle("Cliente #" + miNumero + " (ID Servidor: #" + miIdServidor + ")");
                }
            });
        } else if (mensaje.startsWith("SERVER:WELCOME:")) {
            String[] partes = mensaje.split(":");
            if (partes.length >= 4) {
                miIdServidor = Integer.parseInt(partes[2]);
                String estado = partes[3];
                SwingUtilities.invokeLater(new Runnable() {
                    public void run() {
                        setTitle("Cliente #" + miNumero + " (ID Servidor: #" + miIdServidor + ")");
                    }
                });
                if ("RECONNECT".equals(estado)) {
                    appendMensaje("Reconectado con mi mismo ID de servidor (#" + miIdServidor + ").\n");
                }
            }
        } else if (mensaje.startsWith("SERVER:LIST:")) {
            // Actualiza la lista de clientes en el combo
            actualizarListaClientes(mensaje.substring(12));
        } else if (mensaje.startsWith("SERVER:MSG:")) {
            // Mensaje público
            appendMensaje(mensaje.substring(11) + "\n");
        } else if (mensaje.startsWith("SERVER:PRIVATE:")) {
            // Mensaje privado
            String contenido = mensaje.substring(15);
            appendMensaje("[PRIVADO] " + contenido + "\n");
        } else {
            appendMensaje(mensaje + "\n");
        }
    }

    /**
     * Actualiza el combo con la lista de clientes conectados
     */
    private void actualizarListaClientes(String lista) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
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
        });
    }

    private void enviarMensaje() {
        if (out != null && !mensajeTxt.getText().isEmpty()) {
            String mensaje = mensajeTxt.getText();
            String destino = (String) comboDestinatario.getSelectedItem();

            if (destino == null) {
                appendMensaje("No hay destinatario disponible en este momento.\n");
                return;
            }

            if (destino.equals("Todos")) {
                out.println("TODOS:" + mensaje);
                appendMensaje("Yo (a todos): " + mensaje + "\n");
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