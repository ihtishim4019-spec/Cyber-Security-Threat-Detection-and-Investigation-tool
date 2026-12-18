package util;

import ds.*;
import model.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ReportGenerator {

    private static PrintWriter open(String path) throws IOException {
        File f = new File(path);
        File parent = f.getParentFile();
        if (parent != null) parent.mkdirs();
        return new PrintWriter(new BufferedWriter(new FileWriter(f)));
    }

    public static void writeTextReport(String path, SinglyLinkedList<Alert> alerts) throws IOException {
        int[] bySeverity = new int[Severity.values().length];
        int open = 0;
        HashTable<String, Integer> ipCounts = new HashTable<>();
        String topIp = "-";
        int topCount = 0;
        MaxHeap<Alert> heap = new MaxHeap<>();

        for (Alert a : alerts) {
            bySeverity[a.getSeverity().ordinal()]++;
            if (a.getStatus().equals("OPEN")) open++;
            Integer c = ipCounts.get(a.getSourceIp());
            int n = (c == null ? 0 : c) + 1;
            ipCounts.put(a.getSourceIp(), n);
            if (n > topCount) { topCount = n; topIp = a.getSourceIp(); }
            heap.insert(a);
        }

        try (PrintWriter w = open(path)) {
            w.println("===== THREAT REPORT =====");
            w.println("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            w.println("Total alerts: " + alerts.size());
            for (int i = bySeverity.length - 1; i >= 0; i--)
                w.println(Severity.values()[i] + ": " + bySeverity[i]);
            w.println("Open alerts: " + open);
            w.println("Most active IP: " + topIp + " (" + topCount + " alerts)");
            w.println();
            w.println("--- Alerts (ordered by severity) ---");
            while (!heap.isEmpty()) w.println(heap.extractMax());
        }
    }

    public static void writeCsv(String path, SinglyLinkedList<Alert> alerts) throws IOException {
        try (PrintWriter w = open(path)) {
            w.println("id,severity,source_ip,status,description");
            for (Alert a : alerts) {
                w.println(a.getId() + "," + a.getSeverity() + "," + a.getSourceIp() + ","
                        + a.getStatus() + "," + quote(a.getDescription()));
            }
        }
    }

    private static String quote(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    public static String readFile(String path) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append("\n");
        }
        return sb.toString();
    }
}