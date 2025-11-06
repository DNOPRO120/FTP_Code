package org.example.client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class FTPClientUI extends JFrame {

    private final JTextArea terminal = new JTextArea();
    private final JTextField hostField = new JTextField("127.0.0.1");
    private final JTextField userField = new JTextField("admin");
    private final JPasswordField passField = new JPasswordField("12345");
    private final JButton connectBtn = new JButton("Connect");
    private final JButton loginBtn = new JButton("Login");
    private final JButton listBtn = new JButton("List Files");
    private final JButton uploadBtn = new JButton("Upload");
    private final JButton downloadBtn = new JButton("Download");
    private final JButton quitBtn = new JButton("Quit");

    private FTPClient ftpClient;
    private final List<String> currentFileList = new ArrayList<>();

    public FTPClientUI() {
        setTitle("Mini FTP Client (Swing)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(600, 400);
        setLocationRelativeTo(null);

        JPanel topPanel = new JPanel(new GridLayout(2, 4, 5, 5));
        topPanel.setBorder(new EmptyBorder(10, 10, 5, 10));
        topPanel.add(new JLabel("Server IP:"));
        topPanel.add(hostField);
        topPanel.add(new JLabel("User:"));
        topPanel.add(userField);
        topPanel.add(new JLabel("Password:"));
        topPanel.add(passField);
        topPanel.add(connectBtn);
        topPanel.add(loginBtn);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        buttonPanel.add(listBtn);
        buttonPanel.add(uploadBtn);
        buttonPanel.add(downloadBtn);
        buttonPanel.add(quitBtn);

        terminal.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(terminal);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        initActions();
    }

    private void initActions() {
        connectBtn.addActionListener(e -> {
            try {
                ftpClient = new FTPClient();
                String msg = ftpClient.connect(hostField.getText(), 5050, 3000);
                log("✅ Connected: " + msg);
            } catch (Exception ex) {
                log("❌ Connect failed: " + ex.getMessage());
            }
        });

        loginBtn.addActionListener(e -> {
            try {
                String userResp = ftpClient.sendSimple("USER " + userField.getText());
                log(userResp);
                String passResp = ftpClient.sendSimple("PASS " + new String(passField.getPassword()));
                log(passResp);
            } catch (Exception ex) {
                log("❌ Login failed: " + ex.getMessage());
            }
        });

        listBtn.addActionListener(e -> {
            try {
                log("📂 Listing files...");
                List<String> files = ftpClient.listFiles();
                currentFileList.clear();
                int index = 1;
                for (String f : files) {
                    String numbered = "[" + index + "] " + f;
                    log(numbered);
                    currentFileList.add(f);
                    index++;
                }
                log("✅ End of list (" + currentFileList.size() + " files)");
            } catch (Exception ex) {
                log("❌ List failed: " + ex.getMessage());
            }
        });

        uploadBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();
                try {
                    ftpClient.upload(file.getName(), file);
                    log("⬆ Uploaded: " + file.getName());
                } catch (Exception ex) {
                    log("❌ Upload failed: " + ex.getMessage());
                }
            }
        });

        downloadBtn.addActionListener(e -> {
            if (currentFileList.isEmpty()) {
                log("⚠ No files listed. Press 'List Files' first.");
                return;
            }

            String input = JOptionPane.showInputDialog(this, "Enter file number to download:");
            if (input == null || input.isBlank()) return;

            try {
                int idx = Integer.parseInt(input.trim());
                if (idx < 1 || idx > currentFileList.size()) {
                    log("❌ Invalid file number.");
                    return;
                }

                String fileEntry = currentFileList.get(idx - 1);
                // Nếu server gửi thông tin file có dạng "F\tfilename\tsize", tách theo tab:
                String[] parts = fileEntry.split("\\t");
                String filename = (parts.length > 1) ? parts[1] : fileEntry.trim();

                JFileChooser chooser = new JFileChooser();
                chooser.setSelectedFile(new File(filename));
                if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                    File target = chooser.getSelectedFile();
                    ftpClient.download(filename, target);
                    log("⬇ Downloaded: " + filename);
                }

            } catch (Exception ex) {
                log("❌ Download failed: " + ex.getMessage());
            }
        });

        quitBtn.addActionListener(e -> {
            try {
                ftpClient.quit();
                log("👋 Disconnected.");
            } catch (Exception ex) {
                log("❌ Quit failed: " + ex.getMessage());
            }
        });
    }

    private void log(String msg) {
        terminal.append(msg + "\n");
        terminal.setCaretPosition(terminal.getDocument().getLength());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new FTPClientUI().setVisible(true));
    }
}
