import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;

public class Server {
    public static void main(String[] args) throws IOException {
        int port = 7001;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port argument, using default 7001.");
            }
        }

        ServerSocket serverSocket = new ServerSocket(port);
        System.out.println("Server started on port " + port);

        while (true) {
            Socket socket = serverSocket.accept();
            System.out.println("New client attempting to connect from " + socket.getInetAddress().getHostAddress());

            // Registration (addClient, coordinator assignment) happens inside
            // ClientHandler.run() AFTER the ID and username have been validated
            ClientHandler client = new ClientHandler(socket);
            client.start();
        }
    }

    // Called when coordinator leaves — picks next available client
    public static void electNewCoordinator() {
        ServerManager manager = ServerManager.getInstance();
        List<ClientHandler> clients = manager.getClients();

        if (clients.isEmpty()) {
            System.out.println("[Server] No clients remaining. Group is empty.");
            return;
        }

        ClientHandler old = manager.getCoordinator();
        if (old != null) old.setCoordinator(false);

        ClientHandler newCoordinator = clients.get(0);
        manager.setCoordinator(newCoordinator);
        newCoordinator.setCoordinator(true);

        System.out.println("[Server] New coordinator elected: " + newCoordinator.username);

        for (ClientHandler c : clients) {
            c.sendMessage("Coordinator has changed. New coordinator: " + newCoordinator.username);
        }

        newCoordinator.startPing();
    }
}