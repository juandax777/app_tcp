package org.vinni.cliente.gui;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.*;
import java.net.Socket;

/**
 * author: Vinni 2024
 * Mejorado: Cliente TCP con soporte para transferencia de archivos
 */
public class PrincipalCli extends javax.swing.JFrame {

    private final int PORT = 12345;
    private Socket socket;
    private DataOutputStream dosArchivos;
    private PrintWriter out;
    private BufferedReader in;
    private JFileChooser fileChooser;
    private boolean conectado = false;

    public PrincipalCli() {
        initComponents();
        fileChooser = new JFileChooser();
        configurarFileChooser();
    }

    /**
     * Configurar el FileChooser
     */
    private void configurarFileChooser() {
        fileChooser.setDialogTitle("Seleccionar archivo a enviar");
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        fileChooser.setAcceptAllFileFilterUsed(true);

        // Carpeta inicial: Downloads
        File descargas = new File(System.getProperty("user.home"), "Downloads");
        if (descargas.exists()) {
            fileChooser.setCurrentDirectory(descargas);
        } else {
            fileChooser.setCurrentDirectory(new File(System.getProperty("user.home")));
        }
    }

    @SuppressWarnings("unchecked")
    private void initComponents() {
        this.setTitle("Cliente TCP - Transferencia de Archivos");
        bConectar = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        mensajesTxt = new javax.swing.JTextArea();
        mensajeTxt = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        btEnviar = new javax.swing.JButton();
        btEnviarArchivo = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(null);

        // Botón conectar
        bConectar.setFont(new java.awt.Font("Segoe UI", 0, 14));
        bConectar.setText("CONECTAR CON SERVIDOR");
        bConectar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bConectarActionPerformed(evt);
            }
        });
        getContentPane().add(bConectar);
        bConectar.setBounds(260, 40, 210, 40);

        // Etiqueta título
        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 14));
        jLabel1.setForeground(new java.awt.Color(204, 0, 0));
        jLabel1.setText("CLIENTE TCP : TRANSFERENCIA DE ARCHIVOS");
        getContentPane().add(jLabel1);
        jLabel1.setBounds(60, 10, 380, 17);

        // Área de mensajes
        mensajesTxt.setColumns(20);
        mensajesTxt.setRows(5);
        mensajesTxt.setEditable(false);
        mensajesTxt.setLineWrap(true);
        jScrollPane1.setViewportView(mensajesTxt);
        getContentPane().add(jScrollPane1);
        jScrollPane1.setBounds(30, 260, 410, 100);

        // Campo de texto para mensaje
        mensajeTxt.setFont(new java.awt.Font("Verdana", 0, 14));
        getContentPane().add(mensajeTxt);
        mensajeTxt.setBounds(40, 120, 350, 30);

        // Etiqueta mensaje
        jLabel2.setFont(new java.awt.Font("Verdana", 0, 14));
        jLabel2.setText("Mensaje:");
        getContentPane().add(jLabel2);
        jLabel2.setBounds(20, 90, 120, 30);

        // Botón enviar mensaje
        btEnviar.setFont(new java.awt.Font("Verdana", 0, 14));
        btEnviar.setText("Enviar Mensaje");
        btEnviar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btEnviarActionPerformed(evt);
            }
        });
        getContentPane().add(btEnviar);
        btEnviar.setBounds(327, 160, 140, 27);

        // Etiqueta información
        jLabel3.setFont(new java.awt.Font("Verdana", 0, 12));
        jLabel3.setText("Tamaño: 1KB - 5MB | Extensiones prohibidas: .exe, .wat, .bat, .bar");
        getContentPane().add(jLabel3);
        jLabel3.setBounds(30, 200, 400, 20);

        // Botón enviar archivo
        btEnviarArchivo.setFont(new java.awt.Font("Verdana", 0, 14));
        btEnviarArchivo.setText("Enviar Archivo");
        btEnviarArchivo.setBackground(new java.awt.Color(0, 153, 102));
        btEnviarArchivo.setForeground(java.awt.Color.WHITE);
        btEnviarArchivo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btEnviarArchivoActionPerformed(evt);
            }
        });
        getContentPane().add(btEnviarArchivo);
        btEnviarArchivo.setBounds(40, 160, 140, 27);

        setSize(new java.awt.Dimension(491, 420));
        setLocationRelativeTo(null);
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
    private javax.swing.JButton btEnviar;
    private javax.swing.JButton btEnviarArchivo;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextArea mensajesTxt;
    private JTextField mensajeTxt;
    // End of variables declaration

    /**
     * Conectar al servidor
     */
    private void bConectarActionPerformed(java.awt.event.ActionEvent evt) {
        conectar();
    }

    /**
     * Enviar mensaje de texto
     */
    private void btEnviarActionPerformed(java.awt.event.ActionEvent evt) {
        if (!conectado) {
            JOptionPane.showMessageDialog(this, "Por favor, conéctate al servidor primero");
            return;
        }
        enviarMensaje();
    }

    /**
     * Enviar archivo
     */
    private void btEnviarArchivoActionPerformed(java.awt.event.ActionEvent evt) {
        if (!conectado) {
            JOptionPane.showMessageDialog(this, "Por favor, conéctate al servidor primero");
            return;
        }

        int returnVal = fileChooser.showOpenDialog(this);

        if (returnVal == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();

            System.out.println("Archivo seleccionado: " + file.getAbsolutePath());
            System.out.println("Existe: " + file.exists());
            System.out.println("Es archivo: " + file.isFile());
            System.out.println("Tamaño: " + file.length() + " bytes");

            if (!file.exists() || !file.isFile()) {
                JOptionPane.showMessageDialog(this,
                        "❌ El archivo no existe o no es válido",
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (!validarArchivo(file)) {
                JOptionPane.showMessageDialog(this,
                        "❌ Archivo no válido:\n" +
                                "- Extensiones prohibidas: .exe, .wat, .bat, .bar\n" +
                                "- Tamaño debe estar entre 1KB y 5MB\n" +
                                "- Tamaño actual: " + (file.length() / 1024) + "KB",
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                enviarArchivo(file);
                mensajesTxt.append("✅ Archivo enviado: " + file.getName() +
                        " (" + (file.length() / 1024) + "KB)\n");
            } catch (IOException e) {
                mensajesTxt.append("❌ Error enviando archivo: " + e.getMessage() + "\n");
                e.printStackTrace();
            }
        } else if (returnVal == JFileChooser.CANCEL_OPTION) {
            mensajesTxt.append("⚠️  Selección de archivo cancelada\n");
        }
    }

    /**
     * Validar archivo (extensión y tamaño)
     */
    private boolean validarArchivo(File file) {
        if (!file.exists() || !file.isFile()) {
            return false;
        }

        // Validar extensión
        String nombre = file.getName().toLowerCase();
        if (nombre.endsWith(".exe") ||
                nombre.endsWith(".wat") ||
                nombre.endsWith(".bat") ||
                nombre.endsWith(".bar")) {
            return false;
        }

        // Validar tamaño (1KB mínimo, 5MB máximo)
        long tamaño = file.length();
        long MIN_SIZE = 1024;
        long MAX_SIZE = 5 * 1024 * 1024;

        return (tamaño >= MIN_SIZE && tamaño <= MAX_SIZE);
    }

    /**
     * Enviar archivo al servidor
     */
    private void enviarArchivo(File file) throws IOException {
        if (socket == null || socket.isClosed()) {
            throw new IOException("Socket no conectado");
        }

        DataOutputStream dos = new DataOutputStream(socket.getOutputStream());

        dos.writeUTF("ARCHIVO");
        dos.writeUTF(file.getName());
        dos.writeLong(file.length());

        FileInputStream fis = new FileInputStream(file);
        byte[] buffer = new byte[4096];
        int bytesLeídos;
        while ((bytesLeídos = fis.read(buffer)) > 0) {
            dos.write(buffer, 0, bytesLeídos);
        }
        dos.flush();
        fis.close();
    }

    /**
     * Conectar al servidor
     */
    private void conectar() {
        if (conectado) {
            JOptionPane.showMessageDialog(this, "Ya estás conectado al servidor");
            return;
        }

        try {
            socket = new Socket("localhost", PORT);
            out = new PrintWriter(socket.getOutputStream(), true);
            dosArchivos = new DataOutputStream(socket.getOutputStream());
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            conectado = true;
            mensajesTxt.append("✅ Conectado al servidor\n");
            JOptionPane.showMessageDialog(this, "Conectado exitosamente");

            new Thread(() -> {
                try {
                    String mensaje;
                    while ((mensaje = in.readLine()) != null) {
                        mensajesTxt.append("📩 Servidor: " + mensaje + "\n");
                    }
                } catch (IOException ex) {
                    if (conectado) {
                        mensajesTxt.append("❌ Desconectado del servidor\n");
                        conectado = false;
                    }
                }
            }).start();

        } catch (IOException e) {
            conectado = false;
            JOptionPane.showMessageDialog(this,
                    "❌ Error de conexión: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            mensajesTxt.append("❌ Error conectando: " + e.getMessage() + "\n");
        }
    }

    /**
     * Enviar mensaje de texto
     */
    private void enviarMensaje() {
        String mensaje = mensajeTxt.getText().trim();
        if (mensaje.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Por favor, escribe un mensaje");
            return;
        }

        try {
            out.println(mensaje);
            mensajesTxt.append("📤 Tú: " + mensaje + "\n");
            mensajeTxt.setText("");
        } catch (Exception e) {
            mensajesTxt.append("❌ Error enviando mensaje: " + e.getMessage() + "\n");
        }
    }
}