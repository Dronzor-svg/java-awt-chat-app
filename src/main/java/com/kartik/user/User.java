package com.kartik.user;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;

public class User {
    private String username;
    private Socket socket;
    private PrintWriter writer;

    public User(String username, Socket socket) throws IOException {
        this.username = username; 
        this.socket = socket;
        this.writer = new PrintWriter(socket.getOutputStream(), true);
    }

    public String getUsername() {
        return username;
    }

    public void sendMessage(String message) {
        writer.println(message);
    }
}
