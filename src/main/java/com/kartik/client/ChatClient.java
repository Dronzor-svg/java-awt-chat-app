package com.kartik.client;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class ChatClient extends JFrame {
    private JTextArea chatArea = new JTextArea(20, 50);
    private PlaceholderTextField inputField = new PlaceholderTextField("Type your message here...", 40);
    private JButton sendButton = new JButton("Send");

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    public ChatClient(String serverAddress, int port, String username) throws IOException {
        // Setup networking
        socket = new Socket(serverAddress, port);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        writer = new PrintWriter(socket.getOutputStream(), true);

        // Send username to server
        writer.println(username);

        // Setup GUI
        setTitle("Chat Client - " + username);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        // Configure chat area
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        chatArea.setForeground(Color.DARK_GRAY);
        chatArea.setBackground(new Color(245, 245, 245)); // Light gray background
        chatArea.setMargin(new Insets(10, 10, 10, 10));
        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        // Input panel setup
        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        inputPanel.setBackground(Color.WHITE);
        inputField.setPreferredSize(new Dimension(350, 30));
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        inputField.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY, 1));

        sendButton.setPreferredSize(new Dimension(80, 30));
        sendButton.setBackground(new Color(62, 120, 238));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.setBorder(BorderFactory.createEmptyBorder());
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        sendButton.setToolTipText("Send your message");

        inputPanel.add(inputField);
        inputPanel.add(sendButton);

        add(scrollPane, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);

        // Enter to send; Ctrl+Enter newline
        inputField.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && !e.isControlDown()) {
                    sendButton.doClick();
                    e.consume();
                }
            }
        });

        // Send message action
        ActionListener sendAction = e -> {
            String message = inputField.getText().trim();
            if (!message.isEmpty()) {
                writer.println(message);
                inputField.setText("");
            }
        };
        sendButton.addActionListener(sendAction);
        inputField.addActionListener(sendAction);

        // Listen for server messages
        new Thread(() -> {
            try {
                String message;
                while ((message = reader.readLine()) != null) {
                    final String formattedMsg = message + "\n";
                    SwingUtilities.invokeLater(() -> {
                        chatArea.append(formattedMsg);
                        chatArea.setCaretPosition(chatArea.getDocument().getLength());
                        Toolkit.getDefaultToolkit().beep();  // sound notification
                    });
                }
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Connection lost.", "Error", JOptionPane.ERROR_MESSAGE);
                    System.exit(0);
                });
            }
        }).start();
    }

    // Custom JTextField with placeholder text
    static class PlaceholderTextField extends JTextField {
        private String placeholder;
        public PlaceholderTextField(String placeholder, int columns) {
            super(columns);
            this.placeholder = placeholder;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && !(FocusManager.getCurrentKeyboardFocusManager().getFocusOwner() == this)) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Color.GRAY);
                g2.drawString(placeholder, getInsets().left, g.getFontMetrics().getMaxAscent() + getInsets().top);
                g2.dispose();
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String serverAddress = JOptionPane.showInputDialog("Enter server IP address:");
            int port = 12345;
            String username = JOptionPane.showInputDialog("Enter your username:");

            if (serverAddress != null && !serverAddress.trim().isEmpty() &&
                    username != null && !username.trim().isEmpty()) {
                try {
                    new ChatClient(serverAddress.trim(), port, username.trim());
                } catch (IOException e) {
                    JOptionPane.showMessageDialog(null, "Unable to connect to server: " + e.getMessage(),
                            "Connection Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(null, "Server address and username required to join chat.",
                        "Input Required", JOptionPane.WARNING_MESSAGE);
            }
        });
    }
}




