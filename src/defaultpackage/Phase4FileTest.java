package defaultpackage;

import ds.*;
import engine.*;
import model.*;
import util.ReportGenerator;

public class Phase4FileTest {
    public static void main(String[] args) throws Exception {
        TrafficSimulator sim = new TrafficSimulator();
        ThreatDetector detector = new ThreatDetector();
        SinglyLinkedList<NetworkEvent> events = new SinglyLinkedList<>();
        SinglyLinkedList<Alert> alerts = new SinglyLinkedList<>();

        for (int i = 0; i < 100; i++) {
            NetworkEvent e = sim.generate();
            events.add(e);
            Alert a = detector.analyze(e);
            if (a != null) alerts.add(a);
        }

        // Investigation
        InvestigationManager mgr = new InvestigationManager();
        Alert first = alerts.get(0);
        mgr.addNote(first, "IP ki history check ki");
        mgr.updateStatus(first, "IN_PROGRESS");
        mgr.addNote(first, "Firewall rule added");
        System.out.println("--- History ---");
        mgr.printHistory();

        mgr.undo();
        System.out.println("\n--- After undo ---");
        mgr.printHistory();
        System.out.println("Alert status ab: " + first.getStatus());

        System.out.println("\n--- IP Investigation ---");
        System.out.println(mgr.investigateIp(first.getSourceIp(), events));

        // Reports
        ReportGenerator.writeTextReport("reports/threat_report.txt", alerts);
        ReportGenerator.writeCsv("reports/alerts.csv", alerts);
        System.out.println("\n--- reports/threat_report.txt (loaded from file) ---");
        System.out.println(ReportGenerator.readFile("reports/threat_report.txt"));
    }
}