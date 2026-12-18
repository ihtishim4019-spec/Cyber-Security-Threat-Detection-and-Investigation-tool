package tests;

import ds.*;
import engine.*;
import model.*;

/** Plain Java self-checking test runner for the coursework project. */
public class AllTests {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        test("SinglyLinkedList empty and duplicates", () -> {
            SinglyLinkedList<Integer> list = new SinglyLinkedList<>();
            check(list.isEmpty(), "empty");
            list.add(3); list.add(3); list.add(7);
            check(list.size() == 3 && list.get(1) == 3, "duplicates");
        });
        test("DoublyLinkedList add, remove and get", () -> {
            DoublyLinkedList<Integer> list = new DoublyLinkedList<>();
            check(list.isEmpty(), "empty");
            list.addFirst(2); list.addLast(4); list.addFirst(1);
            check(list.get(1) == 2 && list.removeFirst() == 1 && list.removeLast() == 4, "operations");
        });
        test("CircularLinkedList overflow", () -> {
            CircularLinkedList<Integer> list = new CircularLinkedList<>(3);
            list.add(1); list.add(2); list.add(3); list.add(4);
            check(list.size() == 3 && list.getOldest() == 2 && list.getNewest() == 4, "rotation");
        });
        test("Stack and Queue", () -> {
            Stack<Integer> stack = new Stack<>(); check(stack.isEmpty(), "stack empty");
            stack.push(1); stack.push(2); check(stack.pop() == 2 && stack.peek() == 1, "stack");
            Queue<Integer> queue = new Queue<>(); check(queue.isEmpty(), "queue empty");
            queue.enqueue(5); queue.enqueue(6); check(queue.dequeue() == 5, "queue");
        });
        test("CircularQueue overflow", () -> {
            CircularQueue<Integer> queue = new CircularQueue<>(2);
            check(queue.enqueue(1) && queue.enqueue(2) && !queue.enqueue(3), "capacity");
            check(queue.dequeue() == 1 && queue.enqueue(3), "reuse");
        });
        test("PriorityQueue and MaxHeap", () -> {
            PriorityQueue<Integer> queue = new PriorityQueue<>();
            check(queue.isEmpty(), "empty");
            queue.enqueue(2); queue.enqueue(9); queue.enqueue(5);
            check(queue.dequeue() == 9 && queue.dequeue() == 5, "priority");
        });
        test("HashTable, Trie and trees", () -> {
            HashTable<String,Integer> table = new HashTable<>(); table.put("A",1); table.put("A",2);
            check(table.get("A") == 2 && table.size() == 1, "hash table");
            Trie trie = new Trie(); trie.insert("192.168"); trie.insert("192.169");
            check(trie.wordsWithPrefix("192.1").size() == 2, "trie");
            BinarySearchTree<Integer> bst = new BinarySearchTree<>(); bst.insert(3); bst.insert(1); bst.insert(2);
            check(bst.toList().get(0) == 1 && bst.height() > 0, "bst");
            AVLTree<Integer> avl = new AVLTree<>(); for(int i=1;i<=7;i++)avl.insert(i);
            check(avl.contains(4) && avl.height() == 3, "avl");
        });
        test("BinaryTree traversals", () -> {
            BinaryTree<Integer> tree = new BinaryTree<>(); tree.insert(1); tree.insert(2); tree.insert(3);
            check(tree.preorderList().get(0) == 1 && tree.inorderList().size() == 3 && tree.postorderList().size() == 3, "traversals");
        });
        test("ThreatDetector rules", () -> {
            ThreatDetector detector = new ThreatDetector();
            Alert scan = detector.analyze(new NetworkEvent(1,"10.0.0.66","192.168.1.100",EventType.PORT_SCAN,100));
            check(scan != null && scan.getSeverity() == Severity.HIGH, "port scan");
            Alert transfer = detector.analyze(new NetworkEvent(2,"10.0.0.66","192.168.1.100",EventType.DATA_TRANSFER,6000000));
            check(transfer != null && transfer.getSeverity() == Severity.CRITICAL, "transfer");
        });
        test("Expression conversion and evaluation", () -> {
            String postfix = ExpressionConverter.infixToPostfix("(F&U)|P");
            String prefix = ExpressionConverter.infixToPrefix("(F&U)|P");
            check(postfix.equals("FU&P|") && prefix.equals("|&FUP"), "conversion");
            HashTable<String,Integer> vars = new HashTable<>(); vars.put("F",1); vars.put("U",0); vars.put("P",1);
            check(ExpressionEvaluator.evaluatePostfix(postfix,vars)==1 && ExpressionEvaluator.evaluatePrefix(prefix,vars)==1, "evaluation");
        });
        test("ExpressionTree", () -> {
            ExpressionTree tree = new ExpressionTree(); tree.buildFromPostfix("12+");
            check(tree.toInfix().equals("(1+2)") && tree.toPostfix().equals("12+") && tree.height() == 2, "tree");
        });
        test("Graph BFS, DFS and shortest path", () -> {
            Graph graph = new Graph(4); graph.addEdge("A","B",2); graph.addEdge("B","C",3); graph.addEdge("A","D",10);
            check(graph.bfs("A").size() == 4 && graph.dfs("A").size() == 4, "traversal");
            String path = graph.shortestPath("A","C");
            check(path.contains("A -> B -> C") && graph.getEdges().size() == 3, "dijkstra");
        });
        test("Graph grows and updates duplicate edges", () -> {
            Graph graph = new Graph(1);
            graph.addEdge("A", "B", 8);
            graph.addEdge("B", "A", 2);
            graph.addNode("C");
            check(graph.nodeCount() == 3 && graph.getEdges().size() == 1, "unique dynamic edges");
            check(graph.shortestPath("A", "B").contains("distance: 2"), "updated edge weight");
        });
        test("Alert IDs continue and events can raise multiple alerts", () -> {
            ThreatDetector detector = new ThreatDetector();
            detector.setNextId(40);
            SinglyLinkedList<Alert> alerts = detector.analyzeAll(new NetworkEvent(
                    1, "203.0.113.25", "Web Server", EventType.PORT_SCAN, 0));
            check(alerts.size() == 2, "port scan and unknown IP alerts");
            check(alerts.get(0).getId() == 40 && alerts.get(1).getId() == 41, "continued IDs");
        });
        test("Failed login time window and reset", () -> {
            ThreatDetector detector = new ThreatDetector();
            long start = 1_000_000L;
            Alert high = null;
            Alert critical = null;
            for (int i = 0; i < 10; i++) {
                SinglyLinkedList<Alert> found = detector.analyzeAll(new NetworkEvent(i + 1,
                        "192.168.1.5", "Database Server", EventType.LOGIN_FAILED, 0, start + i * 1_000L));
                if (!found.isEmpty()) {
                    if (found.get(0).getSeverity() == Severity.HIGH) high = found.get(0);
                    if (found.get(0).getSeverity() == Severity.CRITICAL) critical = found.get(0);
                }
            }
            check(high != null && critical != null, "5- and 10-attempt thresholds");
            Alert repeatedHigh = null;
            for (int i = 0; i < 5; i++) {
                SinglyLinkedList<Alert> found = detector.analyzeAll(new NetworkEvent(i + 20,
                        "192.168.1.5", "Database Server", EventType.LOGIN_FAILED, 0, start + 20_000L + i * 1_000L));
                if (!found.isEmpty() && found.get(0).getSeverity() == Severity.HIGH) repeatedHigh = found.get(0);
            }
            check(repeatedHigh != null, "counter resets after critical alert");
        });
        test("Failed login attempts outside the time window do not trigger", () -> {
            ThreatDetector detector = new ThreatDetector();
            long start = 2_000_000L;
            for (int i = 0; i < 4; i++) {
                detector.analyzeAll(new NetworkEvent(i + 1, "192.168.1.9", "Database Server",
                        EventType.LOGIN_FAILED, 0, start + i * 1_000L));
            }
            SinglyLinkedList<Alert> alerts = detector.analyzeAll(new NetworkEvent(5,
                    "192.168.1.9", "Database Server", EventType.LOGIN_FAILED, 0, start + 70_000L));
            check(alerts.isEmpty(), "old failures pruned from the one-minute window");
        });
        test("Network matrix grows for new devices", () -> {
            NetworkMatrix matrix = new NetworkMatrix(new String[]{"Router"});
            matrix.record("Client-A", "Router");
            matrix.record("Client-A", "Server-B");
            check(matrix.getDeviceCount() == 3 && matrix.get("Client-A", "Router") == 1,
                    "new source and destination devices");
            check(matrix.totalSentBy("Client-A") == 2 && "Client-A".equals(matrix.getTopTalker()),
                    "traffic totals");
        });
        test("Investigation action is a single undo step", () -> {
            InvestigationManager manager = new InvestigationManager();
            Alert alert = new Alert(7, "Test alert", Severity.HIGH, "192.168.1.7");
            Investigation action = new Investigation(33, 7, "Reviewed", "RESOLVED",
                    "2026-01-01 10:00:00", "analyst");
            manager.recordAction(alert, action);
            InvestigationManager.UndoInfo undo = manager.getUndoInfo();
            check(manager.getHistory().size() == 1 && undo.getInvestigationId() == 33, "one persisted action");
            check(manager.undo() && "OPEN".equals(alert.getStatus()) && manager.getHistory().isEmpty(),
                    "one-step state restore");
            manager.recordAction(alert, action);
            manager.clear();
            check(manager.getHistory().isEmpty() && manager.getUndoInfo() == null, "clear history and undo state");
        });
        test("Alert statuses are validated enum values", () -> {
            Alert alert = new Alert(1, "Status test", Severity.LOW, "192.168.1.1");
            alert.setStatus(AlertStatus.RESOLVED);
            check("RESOLVED".equals(alert.getStatus())
                    && alert.getAlertStatus() == AlertStatus.RESOLVED, "enum and database string compatibility");
            boolean rejected = false;
            try {
                alert.setStatus("UNKNOWN_STATUS");
            } catch (IllegalArgumentException ex) {
                rejected = true;
            }
            check(rejected, "invalid state rejected");
        });
        test("Simulation rejects excessive event counts", () -> {
            gui.AppContext context = new gui.AppContext();
            boolean rejected = false;
            try {
                context.runSimulation(gui.AppContext.MAX_SIMULATION_EVENTS + 1);
            } catch (IllegalArgumentException ex) {
                rejected = true;
            }
            check(rejected, "event count is bounded");
        });
        test("Seeded traffic is reproducible", () -> {
            TrafficSimulator first = new TrafficSimulator(1234L);
            TrafficSimulator second = new TrafficSimulator(1234L);
            for (int i = 0; i < 20; i++) {
                NetworkEvent a = first.generate();
                NetworkEvent b = second.generate();
                check(a.getSourceIp().equals(b.getSourceIp())
                        && a.getDestIp().equals(b.getDestIp())
                        && a.getType() == b.getType()
                        && a.getBytes() == b.getBytes(), "seeded event " + i);
            }
        });
        test("Detection rules are editable and used by analysis", () -> {
            ThreatDetector detector = new ThreatDetector();
            detector.setRule("PORT_SCAN", "F&U");
            SinglyLinkedList<Alert> alerts = detector.analyzeAll(new NetworkEvent(
                    1, "203.0.113.31", "Web Server", EventType.PORT_SCAN, 0));
            check(alerts.size() == 1 && "Unknown IP address".equals(alerts.get(0).getDescription()),
                    "configured port-scan rule");
        });
        test("Demo scenario exercises every detection rule", () -> {
            TrafficSimulator simulator = new TrafficSimulator(7L);
            ThreatDetector detector = new ThreatDetector();
            boolean failedLogin = false;
            boolean unknownIp = false;
            boolean portScan = false;
            boolean largeTransfer = false;
            for (NetworkEvent event : simulator.generateDemoScenario()) {
                for (Alert alert : detector.analyzeAll(event)) {
                    if (alert.getDescription().contains("failed login")) failedLogin = true;
                    if ("Unknown IP address".equals(alert.getDescription())) unknownIp = true;
                    if ("Port scan detected".equals(alert.getDescription())) portScan = true;
                    if (alert.getDescription().startsWith("Large data transfer")) largeTransfer = true;
                }
            }
            check(failedLogin && unknownIp && portScan && largeTransfer, "all demo detections");
        });
        test("Login lockout after five failures", () -> {
            gui.AppContext context = new gui.AppContext();
            for (int i = 0; i < 4; i++) {
                check(context.recordFailedLogin("analyst") == 0, "not locked early");
            }
            check(context.recordFailedLogin("analyst") == 30_000L, "lock after fifth failure");
            check(context.loginLockRemainingMillis("analyst") > 0, "lock is active");
            context.clearFailedLogins("analyst");
            check(context.loginLockRemainingMillis("analyst") == 0, "successful login clears lock");
        });
        test("Event log retains only the latest 5,000 events", () -> {
            gui.AppContext context = new gui.AppContext();
            context.runSimulation(gui.AppContext.MAX_EVENT_LOG_SIZE + 1);
            check(context.eventLog.size() == gui.AppContext.MAX_EVENT_LOG_SIZE
                    && context.totalEventsProcessed == gui.AppContext.MAX_EVENT_LOG_SIZE + 1L,
                    "event log limit and total counter");
        });
        System.out.println("Test summary: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
    private static void test(String name, Runnable test) {
        try { test.run(); System.out.println("PASS: " + name); passed++; }
        catch (Throwable t) { System.out.println("FAIL: " + name + " - " + t.getMessage()); failed++; }
    }
    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
