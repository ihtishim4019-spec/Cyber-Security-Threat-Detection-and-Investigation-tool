package engine;

import ds.HashTable;
import ds.Queue;
import ds.SinglyLinkedList;
import model.*;

/** Evaluates configurable detection expressions against event facts. */
public class ThreatDetector {
    private static final long FAILED_LOGIN_WINDOW_MILLIS = 60_000L;
    private final HashTable<String, Queue<Long>> failedLoginTimes = new HashTable<>();
    private final HashTable<String, Integer> lastFailedLoginThreshold = new HashTable<>();
    private final HashTable<String, Boolean> trustedIps = new HashTable<>();
    private final HashTable<String, Boolean> flaggedUnknown = new HashTable<>();
    private final HashTable<String, String> rules = new HashTable<>();
    private int alertCounter = 1;

    public ThreatDetector() {
        for (int i = 1; i <= 20; i++) trustedIps.put("192.168.1." + i, true);
        trustedIps.put("192.168.1.100", true);
        rules.put("FAILED_LOGIN", "F");
        rules.put("UNKNOWN_IP", "U");
        rules.put("PORT_SCAN", "P");
        rules.put("LARGE_TRANSFER", "B");
    }

    public void setNextId(int nextId) {
        if (nextId < 1) throw new IllegalArgumentException("The next alert ID must be positive.");
        if (nextId > alertCounter) alertCounter = nextId;
    }

    public void resetEventState() {
        failedLoginTimes.clear();
        lastFailedLoginThreshold.clear();
        flaggedUnknown.clear();
    }

    public String getRule(String name) {
        return rules.get(name);
    }

    public void setRule(String name, String expression) {
        if (rules.get(name) == null) throw new IllegalArgumentException("Unknown detection rule.");
        if (expression == null || expression.trim().isEmpty()) {
            throw new IllegalArgumentException("A detection expression is required.");
        }
        HashTable<String, Integer> variables = new HashTable<>();
        variables.put("F", 0);
        variables.put("U", 0);
        variables.put("P", 0);
        variables.put("B", 0);
        String postfix = ExpressionConverter.infixToPostfix(expression.trim());
        ExpressionEvaluator.evaluatePostfix(postfix, variables);
        rules.put(name, expression.trim());
    }

    public Alert analyze(NetworkEvent event) {
        SinglyLinkedList<Alert> alerts = analyzeAll(event);
        return alerts.isEmpty() ? null : alerts.get(0);
    }

    public SinglyLinkedList<Alert> analyzeAll(NetworkEvent event) {
        if (event == null) throw new IllegalArgumentException("Network event is required.");
        SinglyLinkedList<Alert> alerts = new SinglyLinkedList<>();
        String ip = event.getSourceIp();
        int failedThreshold = getNewFailedLoginThreshold(event);

        HashTable<String, Integer> facts = new HashTable<>();
        facts.put("F", failedThreshold > 0 ? 1 : 0);
        facts.put("U", !trustedIps.containsKey(ip) && !flaggedUnknown.containsKey(ip) ? 1 : 0);
        facts.put("P", event.getType() == EventType.PORT_SCAN ? 1 : 0);
        facts.put("B", event.getType() == EventType.DATA_TRANSFER && event.getBytes() > 5_000_000 ? 1 : 0);

        if (failedThreshold > 0 && evaluateRule("FAILED_LOGIN", facts)) {
            Severity severity = failedThreshold >= 10 ? Severity.CRITICAL : Severity.HIGH;
            String description = failedThreshold >= 10
                    ? "10 failed login attempts within one minute - possible brute force"
                    : "5 failed login attempts within one minute";
            alerts.add(new Alert(nextAlertId(), description, severity, ip));
            if (failedThreshold >= 10) {
                Queue<Long> timestamps = failedLoginTimes.get(ip);
                while (timestamps != null && !timestamps.isEmpty()) timestamps.dequeue();
                lastFailedLoginThreshold.put(ip, 0);
            } else {
                lastFailedLoginThreshold.put(ip, failedThreshold);
            }
        }

        if (facts.get("P") == 1 && evaluateRule("PORT_SCAN", facts)) {
            alerts.add(new Alert(nextAlertId(), "Port scan detected", Severity.HIGH, ip));
        }
        if (facts.get("B") == 1 && evaluateRule("LARGE_TRANSFER", facts)) {
            alerts.add(new Alert(nextAlertId(),
                    "Large data transfer: " + event.getBytes() + " bytes", Severity.CRITICAL, ip));
        }
        if (facts.get("U") == 1 && evaluateRule("UNKNOWN_IP", facts)) {
            alerts.add(new Alert(nextAlertId(), "Unknown IP address", Severity.MEDIUM, ip));
            flaggedUnknown.put(ip, true);
        }
        return alerts;
    }

    private int getNewFailedLoginThreshold(NetworkEvent event) {
        if (event.getType() != EventType.LOGIN_FAILED) return 0;
        String ip = event.getSourceIp();
        Queue<Long> timestamps = failedLoginTimes.get(ip);
        if (timestamps == null) {
            timestamps = new Queue<>();
            failedLoginTimes.put(ip, timestamps);
        }
        long cutoff = event.getTimestamp() - FAILED_LOGIN_WINDOW_MILLIS;
        while (!timestamps.isEmpty() && timestamps.peek() < cutoff) timestamps.dequeue();
        timestamps.enqueue(event.getTimestamp());

        int count = timestamps.size();
        Integer previousThreshold = lastFailedLoginThreshold.get(ip);
        int previous = previousThreshold == null ? 0 : previousThreshold;
        if (count < 5) {
            lastFailedLoginThreshold.put(ip, 0);
            return 0;
        }
        if (count >= 10 && previous < 10) return 10;
        if (count >= 5 && previous < 5) return 5;
        return 0;
    }

    private boolean evaluateRule(String name, HashTable<String, Integer> facts) {
        String expression = rules.get(name);
        if (expression == null) throw new IllegalStateException("Missing detection rule: " + name);
        return ExpressionEvaluator.evaluatePostfix(ExpressionConverter.infixToPostfix(expression), facts) == 1;
    }

    private int nextAlertId() {
        if (alertCounter < 1) throw new IllegalStateException("Alert ID range is exhausted.");
        int id = alertCounter;
        alertCounter = alertCounter == Integer.MAX_VALUE ? 0 : alertCounter + 1;
        return id;
    }
}
