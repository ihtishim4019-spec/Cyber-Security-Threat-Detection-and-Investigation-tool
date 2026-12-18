package gui;

import db.AlertDAO;
import db.UserDAO;
import ds.*;
import engine.*;
import model.*;
import java.sql.SQLException;

/** Shared state and operations used by the JavaFX application. */
public class AppContext {
    public static final int MAX_SIMULATION_EVENTS = 10_000;
    public static final int MAX_EVENT_LOG_SIZE = 5_000;

    public User currentUser;
    public final TrafficSimulator trafficSimulator = new TrafficSimulator();
    public final ThreatDetector threatDetector = new ThreatDetector();
    public final Queue<NetworkEvent> incoming = new Queue<>();
    public final SinglyLinkedList<NetworkEvent> eventLog = new SinglyLinkedList<>();
    public long totalEventsProcessed;
    public final CircularQueue<NetworkEvent> recentBuffer = new CircularQueue<>(20);
    public final SinglyLinkedList<Alert> allAlerts = new SinglyLinkedList<>();
    public final CircularLinkedList<String> systemLog = new CircularLinkedList<>(100);
    public final HashTable<String, Integer> failedLoginCounts = new HashTable<>();
    private final HashTable<String, Long> loginLockUntil = new HashTable<>();
    public final Trie flaggedIpTrie = new Trie();
    public final BinarySearchTree<String> flaggedIpBst = new BinarySearchTree<>();
    public final AVLTree<String> flaggedIpAvl = new AVLTree<>();
    public final InvestigationManager investigationManager = new InvestigationManager();
    public final Graph topology = new Graph(16);
    public final NetworkMatrix networkMatrix;
    public final UserDAO userDao = new UserDAO();
    public final AlertDAO alertDao = new AlertDAO();
    private final SinglyLinkedList<Refreshable> refreshables = new SinglyLinkedList<>();

    public AppContext() {
        initializeTopology();
        networkMatrix = new NetworkMatrix(new String[]{
                "Internet", "Firewall", "Router", "Core Switch",
                "Web Server", "Database Server", "DNS Server", "192.168.1.100"
        });
    }

    private void initializeTopology() {
        topology.addEdge("Internet", "Firewall", 1);
        topology.addEdge("Firewall", "Router", 1);
        topology.addEdge("Router", "Core Switch", 1);
        topology.addEdge("Core Switch", "Web Server", 1);
        topology.addEdge("Core Switch", "Database Server", 1);
        topology.addEdge("Core Switch", "DNS Server", 1);
        topology.addNode("192.168.1.100");
        topology.addEdge("Router", "192.168.1.100", 1);
    }

    public void register(Refreshable refreshable) {
        refreshables.add(refreshable);
    }
    public void refreshAll() {
        for (Refreshable r : refreshables) r.refresh();
    }
    public void addLog(String message) {
        systemLog.add(message);
    }

    public synchronized long loginLockRemainingMillis(String username) {
        Long lockedUntil = loginLockUntil.get(normalizeUsername(username));
        if (lockedUntil == null) return 0;
        long remaining = lockedUntil - System.currentTimeMillis();
        if (remaining <= 0) {
            loginLockUntil.put(normalizeUsername(username), 0L);
            return 0;
        }
        return remaining;
    }

    public synchronized long recordFailedLogin(String username) {
        String key = normalizeUsername(username);
        Integer attempts = failedLoginCounts.get(key);
        int nextAttempt = attempts == null ? 1 : attempts + 1;
        if (nextAttempt >= 5) {
            failedLoginCounts.put(key, 0);
            long lockedUntil = System.currentTimeMillis() + 30_000L;
            loginLockUntil.put(key, lockedUntil);
            return 30_000L;
        }
        failedLoginCounts.put(key, nextAttempt);
        return 0;
    }

    public synchronized void clearFailedLogins(String username) {
        String key = normalizeUsername(username);
        failedLoginCounts.put(key, 0);
        loginLockUntil.put(key, 0L);
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(java.util.Locale.ROOT);
    }
    public void runSimulation(int count) {
        if (count < 1) throw new IllegalArgumentException("Event count must be greater than zero.");
        if (count > MAX_SIMULATION_EVENTS) {
            throw new IllegalArgumentException("A simulation can process at most "
                    + MAX_SIMULATION_EVENTS + " events at a time.");
        }
        for (int i = 0; i < count; i++) incoming.enqueue(trafficSimulator.generate());
        processIncoming(count);
    }

    public void runDemoScenario() {
        SinglyLinkedList<NetworkEvent> demoEvents = trafficSimulator.generateDemoScenario();
        for (NetworkEvent event : demoEvents) incoming.enqueue(event);
        processIncoming(demoEvents.size());
    }

    private void processIncoming(int count) {
        while (!incoming.isEmpty()) {
            NetworkEvent event = incoming.dequeue();
            eventLog.add(event);
            totalEventsProcessed++;
            while (eventLog.size() > MAX_EVENT_LOG_SIZE) eventLog.removeFirst();
            if (recentBuffer.isFull()) recentBuffer.dequeue();
            recentBuffer.enqueue(event);
            networkMatrix.record(event.getSourceIp(), event.getDestIp());
            SinglyLinkedList<Alert> detected = threatDetector.analyzeAll(event);
            for (Alert alert : detected) {
                allAlerts.add(alert);
                indexAlert(alert);
            }
        }
        addLog("Simulated " + count + " network events.");
    }

    private void indexAlert(Alert alert) {
        flaggedIpTrie.insert(alert.getSourceIp());
        flaggedIpBst.insert(alert.getSourceIp());
        flaggedIpAvl.insert(alert.getSourceIp());
        boolean newNode = !containsNode(alert.getSourceIp());
        topology.addNode(alert.getSourceIp());
        if (newNode) {
            String attachment = alert.getSourceIp().startsWith("203.")
                    ? "Internet" : "Router";
            topology.addEdge(attachment, alert.getSourceIp(), 1);
        }
    }

    private boolean containsNode(String name) {
        for (String node : topology.getNodeNames()) {
            if (node.equals(name)) return true;
        }
        return false;
    }

    public boolean hasUnsavedAlerts() {
        for (Alert alert : allAlerts) {
            if (!alert.isPersisted()) return true;
        }
        return false;
    }

    public void loadFromDatabase() throws SQLException {
        SinglyLinkedList<Alert> loaded = alertDao.loadAll();
        SinglyLinkedList<Investigation> investigations = alertDao.loadAllInvestigations();
        int nextId = 1;
        for (Alert a : loaded) {
            if (a.getId() == Integer.MAX_VALUE) {
                throw new SQLException("Alert IDs are exhausted; cannot safely generate another alert.");
            }
            if (a.getId() >= nextId) nextId = a.getId() + 1;
        }
        allAlerts.clear();
        flaggedIpTrie.clear();
        flaggedIpBst.clear();
        flaggedIpAvl.clear();
        topology.clear();
        initializeTopology();
        networkMatrix.clearTraffic();
        threatDetector.resetEventState();
        for (Alert a : loaded) {
            allAlerts.add(a);
            indexAlert(a);
        }
        threatDetector.setNextId(nextId);
        investigationManager.clear();
        for (Investigation i : investigations) {
            investigationManager.getHistory().addLast(i);
        }
        addLog("Loaded alerts and investigations from the database.");
    }
    public void saveToDatabase() throws SQLException {
        alertDao.saveAll(allAlerts);
        addLog("Saved alerts to the database.");
    }
}
