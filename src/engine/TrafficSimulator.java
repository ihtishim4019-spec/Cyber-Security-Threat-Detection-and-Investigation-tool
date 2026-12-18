package engine;

import model.EventType;
import model.NetworkEvent;
import ds.SinglyLinkedList;
import java.util.Random;

public class TrafficSimulator {
    private final Random rand;
    private int counter = 1;
    private int demoScenarioCounter;

    private static final String[] ATTACKERS = {"10.0.0.66", "172.16.5.9"};
    private static final String[] DESTINATIONS = {
            "192.168.1.100", "Web Server", "Database Server", "DNS Server"
    };

    public TrafficSimulator() {
        this.rand = new Random();
    }

    public TrafficSimulator(long seed) {
        this.rand = new Random(seed);
    }

    public NetworkEvent generate() {
        String src;
        int r = rand.nextInt(10);
        if (r < 5) src = "192.168.1." + (1 + rand.nextInt(20));
        else if (r < 8) src = ATTACKERS[rand.nextInt(ATTACKERS.length)];
        else src = "203.0.113." + (1 + rand.nextInt(250));

        String dest = DESTINATIONS[rand.nextInt(DESTINATIONS.length)];
        EventType type = EventType.values()[rand.nextInt(EventType.values().length)];
        long bytes = (type == EventType.DATA_TRANSFER) ? rand.nextInt(8_000_000) : rand.nextInt(5000);

        return new NetworkEvent(counter++, src, dest, type, bytes);
    }

    public SinglyLinkedList<NetworkEvent> generateDemoScenario() {
        SinglyLinkedList<NetworkEvent> events = new SinglyLinkedList<>();
        long start = System.currentTimeMillis();
        for (int i = 0; i < 10; i++) {
            events.add(new NetworkEvent(counter++, "10.0.0.66", "Database Server",
                    EventType.LOGIN_FAILED, 0, start + i * 1_000L));
        }
        events.add(new NetworkEvent(counter++, "203.0.113.200", "Web Server",
                EventType.PORT_SCAN, 0, start + 11_000L));
        events.add(new NetworkEvent(counter++, "172.16.5.99", "Database Server",
                EventType.DATA_TRANSFER, 6_000_001L, start + 12_000L));
        int unknownOctet = demoScenarioCounter++ % 254 + 1;
        events.add(new NetworkEvent(counter++, "198.51.100." + unknownOctet, "DNS Server",
                EventType.LOGIN_SUCCESS, 0, start + 13_000L));
        return events;
    }
}