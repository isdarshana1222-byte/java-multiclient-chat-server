import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

class ClientHandler extends Thread {
    Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    public String username;
    private String providedId;

    private boolean isCoordinator = false;
    volatile long lastHeartbeat = System.currentTimeMillis();
    private boolean heartbeatStarted = false;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public String getProvidedId() { return providedId; }
    public void setCoordinator(boolean value) { isCoordinator = value; }
    public boolean isCoordinator() { return isCoordinator; }

    @Override
    public void run() {
        ServerManager manager = ServerManager.getInstance();
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            // Read ID
            providedId = in.readLine();
            if (providedId == null) return;

            if (manager.idExists(providedId)) {
                sendMessage("ERROR: ID '" + providedId + "' is already taken. Please reconnect with a different ID.");
                socket.close();
                return;
            }

            // Read username
            username = in.readLine();
            if (username == null) return;

            if (manager.usernameExists(username)) {
                sendMessage("ERROR: Username '" + username + "' is already taken. Please reconnect with a different username.");
                socket.close();
                return;
            }

            // Validation passed — now register
            manager.addClient(this);

            // First registered client becomes coordinator
            if (manager.getCoordinator() == null) {
                manager.setCoordinator(this);
                isCoordinator = true;
            }

            sendMessage("Your ID is: " + providedId);
            System.out.println(username + " joined the group (ID: " + providedId + ")");

            if (isCoordinator) {
                sendMessage("You are the coordinator.");
                startPing();
            } else {
                ClientHandler coord = manager.getCoordinator();
                if (coord != null) sendMessage("Coordinator is: " + coord.username);
            }

            startHeartbeat();
            broadcast(username + " joined the group (ID: " + providedId + ")");

            String message;
            while ((message = in.readLine()) != null) {
                lastHeartbeat = System.currentTimeMillis();

                if (message.equalsIgnoreCase("/exit")) {
                    System.out.println(username + " left the group.");
                    broadcast(username + " left the group.");
                    break;
                } else if (message.equals("/members")) {
                    sendMembers();
                } else if (message.startsWith("/msg ")) {
                    handlePrivateMessage(message);
                } else if (message.equals("/log")) {
                    sendLog();
                } else {
                    broadcast(username + ": " + message);
                }
            }
        } catch (Exception e) {
            System.out.println((username != null ? username : "Unknown") + " disconnected unexpectedly.");
        } finally {
            cleanup(manager);
        }
    }

    private void cleanup(ServerManager manager) {
        try { socket.close(); } catch (Exception ignored) {}
        manager.removeClient(this);

        if (this == manager.getCoordinator()) {
            manager.setCoordinator(null);
            Server.electNewCoordinator();
        } else {
            if (username != null) broadcast(username + " has left the group.");
        }
    }

    private void broadcast(String message) {
        ServerManager manager = ServerManager.getInstance();
        manager.logMessage(java.time.LocalDateTime.now() + " [BROADCAST] " + message);
        for (ClientHandler client : manager.getClients()) {
            client.sendMessage(message);
        }
    }

    private void sendMembers() {
        ServerManager manager = ServerManager.getInstance();
        sendMessage("Group Members");
        for (ClientHandler client : manager.getClients()) {
            String role = (client == manager.getCoordinator()) ? " [Coordinator]" : "";
            String ip = client.socket.getInetAddress().getHostAddress();
            int port = client.socket.getPort();
            sendMessage(client.username + " (ID: " + client.providedId + ")" + role + " @ " + ip + ":" + port);
        }
    }

    public void sendMessage(String message) {
        if (out != null) out.println(message);
    }

    public void startPing() {
        new Thread(() -> {
            while (isCoordinator && !socket.isClosed()) {
                try {
                    Thread.sleep(20000);
                    ServerManager manager = ServerManager.getInstance();
                    List<ClientHandler> toRemove = new ArrayList<>();

                    for (ClientHandler client : manager.getClients()) {
                        if (client == manager.getCoordinator()) continue;
                        if (System.currentTimeMillis() - client.lastHeartbeat > 40000) {
                            toRemove.add(client);
                        }
                    }

                    for (ClientHandler dead : toRemove) {
                        System.out.println("[Server] " + dead.username + " timed out.");
                        manager.removeClient(dead);
                        broadcast(dead.username + " was removed (timeout).");
                        try { dead.socket.close(); } catch (Exception ignored) {}
                    }

                    System.out.println("[Ping] Checked " + manager.getClients().size() + " client(s).");
                } catch (InterruptedException e) {
                    break;
                }
            }
        }).start();
    }

    private void startHeartbeat() {
        if (heartbeatStarted) return;
        heartbeatStarted = true;
        new Thread(() -> {
            while (!socket.isClosed()) {
                try {
                    Thread.sleep(15000);
                    lastHeartbeat = System.currentTimeMillis();
                } catch (Exception e) { break; }
            }
        }).start();
    }

    private void handlePrivateMessage(String command) {
        String[] parts = command.split(" ", 3);
        if (parts.length < 3) { sendMessage("Usage: /msg <username> <message>"); return; }

        String targetName = parts[1];
        String body = parts[2];
        ServerManager manager = ServerManager.getInstance();
        ClientHandler target = null;

        for (ClientHandler c : manager.getClients()) {
            if (c.username != null && c.username.equals(targetName)) { target = c; break; }
        }

        if (target == null) { sendMessage("User '" + targetName + "' not found."); return; }

        String text = "(private) " + username + " -> " + targetName + ": " + body;
        target.sendMessage(text);
        sendMessage(text);
        manager.logMessage(java.time.LocalDateTime.now() + " [PRIVATE] from=" + username + " to=" + targetName + " msg=" + body);
    }

    private void sendLog() {
        List<String> log = ServerManager.getInstance().getMessageLog();
        sendMessage("Message Log (" + log.size() + " entries)");
        for (String entry : log) sendMessage(entry);
    }
}