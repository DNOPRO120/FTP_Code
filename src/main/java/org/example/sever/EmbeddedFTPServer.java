package org.example.sever;

import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class EmbeddedFTPServer {
    public static final int CONTROL_PORT = 5050;
    private static final String USERNAME = "admin";
    private static final String PASSWORD = "12345";
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final File rootDir;

    public EmbeddedFTPServer(File rootDir) {
        this.rootDir = rootDir;
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(CONTROL_PORT)) {
            System.out.println("[Server] Started on port " + CONTROL_PORT + ", root=" + rootDir.getAbsolutePath());
            while (true) {
                Socket client = serverSocket.accept();
                pool.submit(new ControlHandler(client, rootDir));
            }
        }
    }

    public static void main(String[] args) throws Exception {
        File root = new File("server_files");
        if (!root.exists()) root.mkdirs();
        new EmbeddedFTPServer(root).start();
    }

    static class ControlHandler implements Runnable {
        private final Socket controlSocket;
        private final File rootDir;
        private BufferedReader in;
        private PrintWriter out;
        private boolean loggedIn = false;

        ControlHandler(Socket s, File rootDir) {
            this.controlSocket = s;
            this.rootDir = rootDir;
        }

        @Override
        public void run() {
            String clientAddr = controlSocket.getRemoteSocketAddress().toString();
            System.out.println("[Server] Client connected: " + clientAddr);
            try {
                in = new BufferedReader(new InputStreamReader(controlSocket.getInputStream()));
                out = new PrintWriter(controlSocket.getOutputStream(), true);
                out.println("220 FTP Server Ready");

                String line;
                while ((line = in.readLine()) != null) {
                    String[] parts = line.split(" ", 2);
                    String cmd = parts[0].toUpperCase();
                    String arg = parts.length > 1 ? parts[1] : null;

                    switch (cmd) {
                        case "USER":
                            if (USERNAME.equals(arg)) out.println("331 Username OK, need password");
                            else out.println("530 Invalid user");
                            break;
                        case "PASS":
                            if (PASSWORD.equals(arg)) {
                                loggedIn = true;
                                out.println("230 Login successful");
                            } else out.println("530 Login incorrect");
                            break;
                        case "LIST":
                            if (!ensureLogin()) break;
                            out.println("150 Opening data connection");
                            try (ServerSocket dataServer = new ServerSocket(0)) {
                                out.println("PORT " + dataServer.getLocalPort());
                                Socket dataConn = dataServer.accept();
                                try (PrintWriter pw = new PrintWriter(dataConn.getOutputStream(), true)) {
                                    for (File f : rootDir.listFiles())
                                        pw.println((f.isDirectory() ? "D" : "F") + "\t" + f.getName() + "\t" + f.length());
                                }
                            }
                            out.println("226 Directory send OK");
                            break;
                        case "RETR":
                            if (!ensureLogin()) break;
                            if (arg == null) { out.println("501 Missing filename"); break; }
                            File toSend = new File(rootDir, arg);
                            if (!toSend.exists()) { out.println("550 File not found"); break; }
                            out.println("150 Opening data connection");
                            try (ServerSocket ds = new ServerSocket(0)) {
                                out.println("PORT " + ds.getLocalPort());
                                Socket dataConn = ds.accept();
                                try (BufferedOutputStream bos = new BufferedOutputStream(dataConn.getOutputStream());
                                     BufferedInputStream bis = new BufferedInputStream(new FileInputStream(toSend))) {
                                    bis.transferTo(bos);
                                }
                            }
                            out.println("226 Transfer complete");
                            break;
                        case "STOR":
                            if (!ensureLogin()) break;
                            if (arg == null) { out.println("501 Missing filename"); break; }
                            out.println("150 Ready to receive");
                            try (ServerSocket ds = new ServerSocket(0)) {
                                out.println("PORT " + ds.getLocalPort());
                                Socket dataConn = ds.accept();
                                try (BufferedInputStream bis = new BufferedInputStream(dataConn.getInputStream());
                                     BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(new File(rootDir, arg)))) {
                                    bis.transferTo(bos);
                                }
                            }
                            out.println("226 File stored");
                            break;
                        case "QUIT":
                            out.println("221 Goodbye");
                            controlSocket.close();
                            return;
                        default:
                            out.println("502 Command not implemented");
                    }
                }
            } catch (IOException e) {
                System.err.println("[Server Error] " + e.getMessage());
            }
        }

        private boolean ensureLogin() {
            if (!loggedIn) {
                out.println("530 Please login first");
                return false;
            }
            return true;
        }
    }
}

