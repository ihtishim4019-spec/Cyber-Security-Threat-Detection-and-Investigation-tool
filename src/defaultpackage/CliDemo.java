package defaultpackage;

import ds.*;
import engine.*;
import model.*;

/** Console demonstration retained for coursework testing. */
public class CliDemo {
    public static void main(String[] args) {
        TrafficSimulator simulator = new TrafficSimulator();
        ThreatDetector detector = new ThreatDetector();
        Queue<NetworkEvent> incoming = new Queue<>();
        SinglyLinkedList<NetworkEvent> eventLog = new SinglyLinkedList<>();
        MaxHeap<Alert> alerts = new MaxHeap<>();
        CircularQueue<NetworkEvent> buffer = new CircularQueue<>(10);
        for (int i = 0; i < 100; i++) incoming.enqueue(simulator.generate());
        while (!incoming.isEmpty()) {
            NetworkEvent event = incoming.dequeue();
            eventLog.add(event);
            if (buffer.isFull()) buffer.dequeue();
            buffer.enqueue(event);
            Alert alert = detector.analyze(event);
            if (alert != null) alerts.insert(alert);
        }
        System.out.println("Total events logged: " + eventLog.size());
        System.out.println("Recent buffer size: " + buffer.size());
        System.out.println("Total alerts: " + alerts.size());
        while (!alerts.isEmpty()) System.out.println(alerts.extractMax());
    }
}
