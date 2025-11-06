package org.example.client;

import java.io.*;
import java.net.*;
import java.util.*;

public class FTPClient {
    private Socket controlSocket;
    private BufferedReader in;
    private PrintWriter out;

    public String connect(String host, int port, int timeoutMs) throws IOException {
        controlSocket = new Socket();
        controlSocket.connect(new InetSocketAddress(host, port), timeoutMs);
        in = new BufferedReader(new InputStreamReader(controlSocket.getInputStream()));
        out = new PrintWriter(controlSocket.getOutputStream(), true);
        return in.readLine();
    }

    public String sendSimple(String cmd) throws IOException {
        out.println(cmd);
        return in.readLine();
    }

    public List<String> listFiles() throws IOException {
        out.println("LIST");
        List<String> files = new ArrayList<>();
        String resp;
        while ((resp = in.readLine()) != null) {
            if (resp.startsWith("PORT ")) {
                int port = Integer.parseInt(resp.substring(5).trim());
                try (Socket data = new Socket(controlSocket.getInetAddress(), port);
                     BufferedReader dr = new BufferedReader(new InputStreamReader(data.getInputStream()))) {
                    String l; while ((l = dr.readLine()) != null) files.add(l);
                }
            }
            if (resp.startsWith("226")) break;
        }
        return files;
    }

    public void upload(String filename, File source) throws IOException {
        out.println("STOR " + filename);
        String resp;
        while ((resp = in.readLine()) != null) {
            if (resp.startsWith("PORT ")) {
                int port = Integer.parseInt(resp.substring(5).trim());
                try (Socket data = new Socket(controlSocket.getInetAddress(), port);
                     BufferedOutputStream bos = new BufferedOutputStream(data.getOutputStream());
                     BufferedInputStream bis = new BufferedInputStream(new FileInputStream(source))) {
                    bis.transferTo(bos);
                }
            }
            if (resp.startsWith("226")) break;
        }
    }

    public void download(String filename, File target) throws IOException {
        out.println("RETR " + filename);
        String resp;
        while ((resp = in.readLine()) != null) {
            if (resp.startsWith("PORT ")) {
                int port = Integer.parseInt(resp.substring(5).trim());
                try (Socket data = new Socket(controlSocket.getInetAddress(), port);
                     BufferedInputStream bis = new BufferedInputStream(data.getInputStream());
                     BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(target))) {
                    bis.transferTo(bos);
                }
            }
            if (resp.startsWith("226")) break;
        }
    }

    public void quit() throws IOException {
        out.println("QUIT");
        controlSocket.close();
    }
}
