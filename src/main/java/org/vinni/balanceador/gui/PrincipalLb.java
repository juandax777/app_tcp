package org.vinni.balanceador.gui;

import org.vinni.servidor.gui.PrincipalSrv;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.HashMap;
import java.util.Map;

/**
 * Balanceador TCP de entrada fija (9090) que redirige clientes a workers (9091..N).
 */
public class PrincipalLb extends javax.swing.JFrame {
    private static final int PUERTO_BALANCEADOR = 9090;
    private static final int PUERTO_BASE_WORKER = 9091;
    private static final int WORKERS_MINIMOS = 2;
    private static final int WORKERS_MAXIMOS = 6;
    private static final int MAX_CLIENTES_POR_WORKER = 3;
    private static final int TIMEOUT_ACEPTAR_MS = 1000;
    private static final long RESERVA_TTL_MS = 7000L;

    private volatile boolean activo = false;
    private ServerSocket serverSocket;
    private Thread hiloAceptacion;
    private Thread hiloSupervisor;

    private final Map<Integer, WorkerSlot> workers = new HashMap<>();
    private final Map<String, Integer> tokenAWorker = new HashMap<>();
    private final Map<String, ReservaCupo> reservasPorToken = new HashMap<>();
    private int nextWorkerId = 1;

    public PrincipalLb() {
        initComponents();
    }

    private void initComponents() {
        setTitle("Balanceador TCP (9090)");
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(null);

        bIniciar = new JButton();
        bDetener = new JButton();
        jLabel1 = new JLabel();
        jLabel2 = new JLabel();
        areaLog = new JTextArea();
        jScrollPane1 = new JScrollPane();

        bIniciar.setFont(new java.awt.Font("Segoe UI", 0, 16));
        bIniciar.setText("INICIAR LB");
        bIniciar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                iniciarBalanceador();
            }
        });
        getContentPane().add(bIniciar);
        bIniciar.setBounds(20, 50, 150, 38);

        bDetener.setFont(new java.awt.Font("Segoe UI", 0, 16));
        bDetener.setText("DETENER LB");
        bDetener.setEnabled(false);
        bDetener.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                detenerBalanceador();
            }
        });
        getContentPane().add(bDetener);
        bDetener.setBounds(185, 50, 160, 38);

        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 14));
        jLabel1.setForeground(new java.awt.Color(0, 102, 153));
        jLabel1.setText("BALANCEADOR TCP (PUERTO 9090)");
        getContentPane().add(jLabel1);
        jLabel1.setBounds(20, 12, 330, 17);

        jLabel2.setFont(new java.awt.Font("Verdana", 0, 12));
        jLabel2.setText("Workers: 9091..N | Reintento y auto-recuperacion activos");
        getContentPane().add(jLabel2);
        jLabel2.setBounds(20, 95, 410, 18);

        areaLog.setEditable(false);
        areaLog.setBackground(java.awt.Color.WHITE);
        areaLog.setForeground(java.awt.Color.BLACK);
        areaLog.setColumns(30);
        areaLog.setRows(10);
        jScrollPane1.setViewportView(areaLog);
        getContentPane().add(jScrollPane1);
        jScrollPane1.setBounds(20, 125, 500, 230);

        setSize(new java.awt.Dimension(560, 430));
        setLocationRelativeTo(null);
    }

    private synchronized void iniciarBalanceador() {
        if (activo) {
            log("El balanceador ya esta activo.\n");
            return;
        }

        try {
            serverSocket = new ServerSocket(PUERTO_BALANCEADOR);
            serverSocket.setSoTimeout(TIMEOUT_ACEPTAR_MS);
            activo = true;
            actualizarEstadoBotones();
            log("Balanceador iniciado en puerto 9090.\n");

            asegurarMinimoWorkers();
            iniciarAceptacionClientes();
            iniciarSupervisor();
        } catch (IOException ex) {
            log("No se pudo iniciar el balanceador: " + ex.getMessage() + "\n");
            activo = false;
            actualizarEstadoBotones();
        }
    }

    private synchronized void detenerBalanceador() {
        if (!activo) {
            return;
        }

        activo = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
            serverSocket = null;
        }

        synchronized (workers) {
            for (WorkerSlot slot : workers.values()) {
                if (slot.worker != null) {
                    slot.worker.dispose();
                }
            }
            workers.clear();
        }

        synchronized (tokenAWorker) {
            tokenAWorker.clear();
        }
        synchronized (workers) {
            reservasPorToken.clear();
        }

        log("Balanceador detenido.\n");
        actualizarEstadoBotones();
    }

    private void iniciarAceptacionClientes() {
        hiloAceptacion = new Thread(new Runnable() {
            public void run() {
                while (activo) {
                    try {
                        Socket cliente = serverSocket.accept();
                        new Thread(new Runnable() {
                            public void run() {
                                atenderSolicitudRedireccion(cliente);
                            }
                        }, "lb-cliente").start();
                    } catch (SocketTimeoutException ignored) {
                    } catch (IOException ex) {
                        if (activo) {
                            log("Error aceptando cliente: " + ex.getMessage() + "\n");
                        }
                    }
                }
            }
        }, "lb-aceptacion");
        hiloAceptacion.setDaemon(true);
        hiloAceptacion.start();
    }

    private void iniciarSupervisor() {
        hiloSupervisor = new Thread(new Runnable() {
            public void run() {
                while (activo) {
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    supervisarWorkers();
                }
            }
        }, "lb-supervisor");
        hiloSupervisor.setDaemon(true);
        hiloSupervisor.start();
    }

    private void atenderSolicitudRedireccion(Socket cliente) {
        try (Socket socket = cliente;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            String hello = in.readLine();
            String token = extraerToken(hello);
            WorkerSlot destino = seleccionarWorker(token);

            if (destino == null) {
                out.println("LB:ERROR:NO_WORKERS");
                log("Sin workers activos para cliente token=" + token + "\n");
                return;
            }

            out.println("LB:REDIRECT:localhost:" + destino.port);
            log("Cliente token=" + token + " redirigido a Servidor #" + destino.id + " (" + destino.port + ")\n");
        } catch (IOException ex) {
            log("Error en redireccion: " + ex.getMessage() + "\n");
        }
    }

    private String extraerToken(String hello) {
        if (hello != null && hello.startsWith("CLIENT:HELLO:")) {
            String[] partes = hello.split(":", 4);
            if (partes.length >= 3 && !partes[2].trim().isEmpty()) {
                return partes[2].trim();
            }
        }
        return "anon-" + System.nanoTime();
    }

    private WorkerSlot seleccionarWorker(String token) {
        synchronized (workers) {
            liberarReservasExpiradas();

            ReservaCupo reservaActual = reservasPorToken.get(token);
            if (reservaActual != null) {
                WorkerSlot reservado = workers.get(reservaActual.workerId);
                if (estaWorkerDisponible(reservado)) {
                    reservaActual.expiraEn = System.currentTimeMillis() + RESERVA_TTL_MS;
                    return reservado;
                }
                reservasPorToken.remove(token);
            }

            Integer idPreferido;
            synchronized (tokenAWorker) {
                idPreferido = tokenAWorker.get(token);
            }
            if (idPreferido != null) {
                WorkerSlot preferido = workers.get(idPreferido);
                if (hayCupo(preferido)) {
                    reservarCupo(token, preferido);
                    return preferido;
                }
            }

            WorkerSlot mejor = null;
            int cargaMin = Integer.MAX_VALUE;
            for (WorkerSlot slot : workers.values()) {
                if (!hayCupo(slot)) {
                    continue;
                }
                int carga = cargaEfectiva(slot);
                if (carga < cargaMin) {
                    cargaMin = carga;
                    mejor = slot;
                }
            }

            if (mejor == null) {
                if (todosLlenosPorCapacidadReal() && workers.size() < WORKERS_MAXIMOS) {
                    int nuevoId = nextWorkerId++;
                    crearWorker(nuevoId);
                    mejor = workers.get(nuevoId);
                    log("Capacidad completa detectada. Creado Servidor #" + nuevoId + " para nueva conexion.\n");
                } else {
                    // Aun existe cupo real, pero puede estar temporalmente reservado por otras redirecciones.
                    return null;
                }
            }

            if (mejor != null) {
                if (!hayCupo(mejor)) {
                    // El worker nuevo puede tardar unos ms en quedar activo.
                    return null;
                }
                reservarCupo(token, mejor);
                synchronized (tokenAWorker) {
                    tokenAWorker.put(token, mejor.id);
                }
            }

            return mejor;
        }
    }

    private boolean estaWorkerDisponible(WorkerSlot slot) {
        return slot != null && slot.worker != null && slot.worker.isDisplayable() && slot.worker.estaActivo();
    }

    private boolean hayCupo(WorkerSlot slot) {
        return estaWorkerDisponible(slot) && cargaEfectiva(slot) < MAX_CLIENTES_POR_WORKER;
    }

    private boolean hayCupoReal(WorkerSlot slot) {
        return estaWorkerDisponible(slot) && slot.worker.getClientesActivos() < MAX_CLIENTES_POR_WORKER;
    }

    private boolean todosLlenosPorCapacidadReal() {
        boolean hayActivos = false;
        for (WorkerSlot slot : workers.values()) {
            if (!estaWorkerDisponible(slot)) {
                continue;
            }
            hayActivos = true;
            if (hayCupoReal(slot)) {
                return false;
            }
        }
        return hayActivos;
    }

    private int cargaEfectiva(WorkerSlot slot) {
        if (slot == null || slot.worker == null) {
            return Integer.MAX_VALUE;
        }
        return slot.worker.getClientesActivos() + slot.reservasPendientes;
    }

    private void reservarCupo(String token, WorkerSlot destino) {
        ReservaCupo existente = reservasPorToken.get(token);
        if (existente != null) {
            if (existente.workerId == destino.id) {
                existente.expiraEn = System.currentTimeMillis() + RESERVA_TTL_MS;
                return;
            }
            WorkerSlot anterior = workers.get(existente.workerId);
            if (anterior != null && anterior.reservasPendientes > 0) {
                anterior.reservasPendientes--;
            }
        }

        destino.reservasPendientes++;
        reservasPorToken.put(token, new ReservaCupo(destino.id, System.currentTimeMillis() + RESERVA_TTL_MS));
    }

    private void liberarReservasExpiradas() {
        long ahora = System.currentTimeMillis();
        reservasPorToken.entrySet().removeIf(entry -> {
            ReservaCupo reserva = entry.getValue();
            boolean expirada = reserva.expiraEn <= ahora;
            WorkerSlot slot = workers.get(reserva.workerId);
            boolean workerNoDisponible = !estaWorkerDisponible(slot);
            if (expirada || workerNoDisponible) {
                if (slot != null && slot.reservasPendientes > 0) {
                    slot.reservasPendientes--;
                }
                return true;
            }
            return false;
        });
    }

    private void supervisarWorkers() {
        if (!activo) {
            return;
        }

        synchronized (workers) {
            for (WorkerSlot slot : workers.values()) {
                if (!estaWorkerDisponible(slot)) {
                    reemplazarWorker(slot.id);
                }
            }
        }

        asegurarMinimoWorkers();
    }

    private void asegurarMinimoWorkers() {
        synchronized (workers) {
            while (workers.size() < WORKERS_MINIMOS) {
                crearWorker(nextWorkerId++);
            }
        }
    }


    private void reemplazarWorker(int id) {
        synchronized (workers) {
            WorkerSlot viejo = workers.get(id);
            int port = PUERTO_BASE_WORKER + (id - 1);

            if (viejo != null && viejo.worker != null) {
                try {
                    viejo.worker.dispose();
                } catch (Exception ignored) {
                }
            }

            reservasPorToken.entrySet().removeIf(entry -> entry.getValue().workerId == id);

            log("Worker caido detectado. Recreando Servidor #" + id + "...\n");
            PrincipalSrv workerNuevo = new PrincipalSrv(id, port, true);
            workerNuevo.setVisible(true);
            workers.put(id, new WorkerSlot(id, port, workerNuevo));

            synchronized (tokenAWorker) {
                tokenAWorker.entrySet().removeIf(entry -> entry.getValue() == id && !workerNuevo.estaActivo());
            }
        }
    }

    private void crearWorker(int id) {
        int port = PUERTO_BASE_WORKER + (id - 1);
        PrincipalSrv worker = new PrincipalSrv(id, port, true);
        worker.setVisible(true);
        workers.put(id, new WorkerSlot(id, port, worker));
        log("Creado Servidor #" + id + " en puerto " + port + " conectado al balanceador.\n");
    }

    private void log(String mensaje) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                areaLog.append(mensaje);
            }
        });
    }

    private void actualizarEstadoBotones() {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                bIniciar.setEnabled(!activo);
                bDetener.setEnabled(activo);
            }
        });
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new PrincipalLb().setVisible(true);
            }
        });
    }

    private static class WorkerSlot {
        private final int id;
        private final int port;
        private final PrincipalSrv worker;
        private int reservasPendientes;

        private WorkerSlot(int id, int port, PrincipalSrv worker) {
            this.id = id;
            this.port = port;
            this.worker = worker;
            this.reservasPendientes = 0;
        }
    }

    private static class ReservaCupo {
        private final int workerId;
        private long expiraEn;

        private ReservaCupo(int workerId, long expiraEn) {
            this.workerId = workerId;
            this.expiraEn = expiraEn;
        }
    }

    private JButton bIniciar;
    private JButton bDetener;
    private JLabel jLabel1;
    private JLabel jLabel2;
    private JTextArea areaLog;
    private JScrollPane jScrollPane1;
}

