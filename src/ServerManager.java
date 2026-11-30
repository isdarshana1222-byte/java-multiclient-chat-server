import java.util.ArrayList;
import java.util.List;

public class ServerManager {
    // Singleton instance
    private static ServerManager instance;

    // List of all connected clients
    private final List<ClientHandler> clients = new ArrayList<>();

    // Current coordinator
    private ClientHandler coordinator;

    // Log of messages with timestamps
    private final List<String> messageLog = new ArrayList<>();

    // Private constructor (Singleton)
    private ServerManager() {}

    // Global access point to the single instance
    public static synchronized ServerManager getInstance() {
        if (instance == null) {
            instance = new ServerManager();
        }
        return instance;
    }

    // Reset instance – used only in unit tests to ensure test isolation
    public static synchronized void resetInstance() {
        instance = null;
    }

    // Client management
    public synchronized List<ClientHandler> getClients() {
        return new ArrayList<>(clients); // return a copy to avoid ConcurrentModificationException
    }

    public synchronized void addClient(ClientHandler client) {
        clients.add(client);
    }

    public synchronized void removeClient(ClientHandler client) {
        clients.remove(client);
    }

    // Check if a username already exists in the group
    public synchronized boolean usernameExists(String username) {
        for (ClientHandler c : clients) {
            if (c.username != null && c.username.equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    // Check if an ID already exists in the group
    public synchronized boolean idExists(String id) {
        for (ClientHandler c : clients) {
            if (c.getProvidedId() != null && c.getProvidedId().equals(id)) {
                return true;
            }
        }
        return false;
    }

    // Coordinator management
    public synchronized ClientHandler getCoordinator() {
        return coordinator;
    }

    public synchronized void setCoordinator(ClientHandler client) {
        this.coordinator = client;
    }

    // Message log
    public synchronized void logMessage(String entry) {
        messageLog.add(entry);
    }

    public synchronized List<String> getMessageLog() {
        return new ArrayList<>(messageLog);
    }
}
