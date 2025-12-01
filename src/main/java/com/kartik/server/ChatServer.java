package com.kartik.server;

import com.kartik.user.User;

import java.io.*;
import java.net.*;
import java.sql.*;
import java.util.*;

public class ChatServer {
    private ServerSocket serverSocket;
    private Set<User> users = Collections.synchronizedSet(new HashSet<>());
    private Connection dbConnection;

    public ChatServer(int port) throws IOException, SQLException {
        // Load MySQL JDBC driver
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }

        // Connect to database
        dbConnection = DriverManager.getConnection("jdbc:mysql://localhost:3306/chatdb", "root", "kartik#19");

        serverSocket = new ServerSocket(port);
        System.out.println("Chat server started on port " + port);
        acceptClients();
    }

    private void acceptClients() {
        while (true) {
            try {
                Socket socket = serverSocket.accept();
                new ClientHandler(socket).start();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private int addUserToDatabase(String username) throws SQLException {
        String checkUser = "SELECT id FROM users WHERE username = ?";
        PreparedStatement checkStmt = dbConnection.prepareStatement(checkUser);
        checkStmt.setString(1, username);
        ResultSet rs = checkStmt.executeQuery();
        if (rs.next()) {
            return rs.getInt("id");
        } else {
            String insertUser = "INSERT INTO users (username) VALUES (?)";
            PreparedStatement insertStmt = dbConnection.prepareStatement(insertUser, Statement.RETURN_GENERATED_KEYS);
            insertStmt.setString(1, username);
            insertStmt.executeUpdate();
            ResultSet keys = insertStmt.getGeneratedKeys();
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
        return -1;
    }

    private void saveMessageToDatabase(int userId, String username, String message) {
        try {
            String insertMessage = "INSERT INTO messages (userid, username, message) VALUES (?, ?, ?)";
            PreparedStatement stmt = dbConnection.prepareStatement(insertMessage);
            stmt.setInt(1, userId);
            stmt.setString(2, username);
            stmt.setString(3, message);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void broadcast(String message, int userId, String username) {
        synchronized (users) {
            saveMessageToDatabase(userId, username, message);
            for (User user : users) {
                user.sendMessage(message);
            }
        }
    }

    private class ClientHandler extends Thread {
        private Socket socket;
        private User user;
        private BufferedReader reader;
        private int userId;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void run() {
            try {
                reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                String username = reader.readLine();
                userId = addUserToDatabase(username);
                user = new User(username, socket);
                users.add(user);
                broadcast(username + " joined the chat", userId, username);

                String message;
                while ((message = reader.readLine()) != null) {
                    broadcast(username + ": " + message, userId, username);
                }

            } catch (IOException | SQLException e) {
                e.printStackTrace();
            } finally {
                if (user != null) {
                    users.remove(user);
                    broadcast(user.getUsername() + " left the chat", userId, user.getUsername());
                }
                try {
                    socket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public static void main(String[] args) {
        try {
            new ChatServer(12345);
        } catch (IOException | SQLException e) {
            e.printStackTrace();
        }
    }
}
