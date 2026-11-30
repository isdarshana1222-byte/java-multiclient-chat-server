import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        String ip = "localhost";
        int port = 7001;

        // Allow optional command-line args: java Client <ip> <port>
        if (args.length >= 1) ip = args[0];
        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port, using default 7001.");
            }
        }
        System.out.print("Enter your unique ID: ");
        String id = scanner.nextLine().trim();

        System.out.print("Enter your username: ");
        String username = scanner.nextLine().trim();

        Socket socket;
        try {
            socket = new Socket(ip, port);
        } catch (Exception e) {
            System.out.println("Could not connect to server at " + ip + ":" + port);
            return;
        }

        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

        // Send ID and username to server
        out.println(id);
        out.println(username);

        // Background thread: read messages from server
        Thread reader = new Thread(() -> {
            try {
                String msg;
                while ((msg = in.readLine()) != null) {
                    System.out.println(msg);
                    // If server rejected us, exit
                    if (msg.startsWith("ERROR:")) {
                        System.exit(1);
                    }
                }
            } catch (Exception e) {
                System.out.println("Disconnected from server.");
            }
        });
        reader.setDaemon(true);
        reader.start();

        System.out.println("Connected! Commands: /exit | /members | /msg <user> <text> | /log");

        // Main loop: read user input and send to server
        while (true) {
            if (!scanner.hasNextLine()) break;
            String message = scanner.nextLine();

            if (message.equalsIgnoreCase("/exit")) {
                out.println("/exit");
                socket.close();
                System.out.println("You have left the group.");
                break;
            }

            out.println(message);
        }
    }
}
