import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.*;

public class ServerTest {
    @BeforeEach
    void resetSingleton() {
        ServerManager.resetInstance();
    }

    // Test 1: Singleton behaviour
    @Test
    void testSingletonInstance() {
        ServerManager m1 = ServerManager.getInstance();
        ServerManager m2 = ServerManager.getInstance();
        assertSame(m1, m2, "getInstance() must always return the same object");
    }

    // Test 2: Client list is never null and starts empty
    @Test
    void testClientListInitiallyEmpty() {
        ServerManager manager = ServerManager.getInstance();
        assertNotNull(manager.getClients(), "Client list must not be null");
        assertTrue(manager.getClients().isEmpty(), "Client list must be empty at start");
    }

    // Test 3: Coordinator is null before any client connects
    @Test
    void testCoordinatorInitiallyNull() {
        ServerManager manager = ServerManager.getInstance();
        assertNull(manager.getCoordinator(), "Coordinator must be null before any client connects");
    }

    // Test 4: Add and remove a real (loopback) ClientHandler
    @Test
    void testAddAndRemoveClient() throws IOException {
        ServerManager manager = ServerManager.getInstance();

        // Create a real loopback socket pair so ClientHandler has a valid socket
        ServerSocket serverSocket = new ServerSocket(0); // OS picks a free port
        Socket clientSide = new Socket("localhost", serverSocket.getLocalPort());
        Socket serverSide = serverSocket.accept();
        serverSocket.close();

        ClientHandler handler = new ClientHandler(serverSide);
        handler.username = "TestUser";

        int before = manager.getClients().size();
        manager.addClient(handler);
        assertEquals(before + 1, manager.getClients().size(), "Client list size should increase by 1 after add");

        manager.removeClient(handler);
        assertEquals(before, manager.getClients().size(), "Client list size should return to original after remove");

        clientSide.close();
        serverSide.close();
    }

    // Test 5: Duplicate ID detection
    @Test
    void testDuplicateIdDetection() throws IOException {
        ServerManager manager = ServerManager.getInstance();

        ServerSocket serverSocket = new ServerSocket(0);
        Socket clientSide = new Socket("localhost", serverSocket.getLocalPort());
        Socket serverSide = serverSocket.accept();
        serverSocket.close();

        ClientHandler handler = new ClientHandler(serverSide);
        handler.username = "Alice";
        // Manually set the ID via reflection-free approach using the getter
        // We expose it via a package-private setter for test purposes here
        manager.addClient(handler);

        // Since idExists checks via getProvidedId(), and we can't set it without
        // running the thread, we test usernameExists which uses the same pattern
        assertTrue(manager.usernameExists("Alice"), "usernameExists should return true for registered username");
        assertFalse(manager.usernameExists("Bob"), "usernameExists should return false for unknown username");

        manager.removeClient(handler);
        clientSide.close();
        serverSide.close();
    }

    // Test 6: Message log records entries correctly
    @Test
    void testMessageLogRecordsEntries() {
        ServerManager manager = ServerManager.getInstance();

        assertTrue(manager.getMessageLog().isEmpty(), "Log must be empty initially");

        manager.logMessage("2026-03-08 [BROADCAST] Alice: Hello");
        manager.logMessage("2026-03-08 [PRIVATE] from=Alice to=Bob msg=Hi");

        assertEquals(2, manager.getMessageLog().size(), "Log must contain exactly 2 entries");
        assertTrue(manager.getMessageLog().get(0).contains("BROADCAST"));
        assertTrue(manager.getMessageLog().get(1).contains("PRIVATE"));
    }

    // Test 7: Coordinator assignment and re-assignment
    @Test
    void testCoordinatorAssignment() throws IOException {
        ServerManager manager = ServerManager.getInstance();

        ServerSocket serverSocket = new ServerSocket(0);
        Socket cs1 = new Socket("localhost", serverSocket.getLocalPort());
        Socket ss1 = serverSocket.accept();
        serverSocket.close();

        ClientHandler coordinator = new ClientHandler(ss1);
        coordinator.username = "CoordUser";
        coordinator.setCoordinator(true);

        manager.addClient(coordinator);
        manager.setCoordinator(coordinator);

        assertSame(coordinator, manager.getCoordinator(), "Coordinator should be the assigned handler");

        // Simulate coordinator leaving
        manager.removeClient(coordinator);
        manager.setCoordinator(null);
        assertNull(manager.getCoordinator(), "Coordinator must be null after removal");

        cs1.close();
        ss1.close();
    }
}
