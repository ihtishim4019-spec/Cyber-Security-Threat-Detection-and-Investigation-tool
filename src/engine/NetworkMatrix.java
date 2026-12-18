package engine;

import ds.HashTable;

public class NetworkMatrix {
    private String[] devices;
    private int[][] matrix;
    private final HashTable<String, Integer> index = new HashTable<>();

    public NetworkMatrix(String[] devices) {
        if (devices == null) throw new IllegalArgumentException("Devices cannot be null.");
        this.devices = new String[0];
        this.matrix = new int[0][0];
        for (String device : devices) addDevice(device);
    }

    // Record a connection or packet from a source to a destination.
    public void record(String src, String dst) {
        addDevice(src);
        addDevice(dst);
        int a = index.get(src), b = index.get(dst);
        matrix[a][b]++;
    }

    public int get(String src, String dst) {
        Integer a = index.get(src), b = index.get(dst);
        if (a == null || b == null) return 0;
        return matrix[a][b];
    }

    public int getDeviceCount() { return devices.length; }

    public String[] getDevices() {
        String[] copy = new String[devices.length];
        System.arraycopy(devices, 0, copy, 0, devices.length);
        return copy;
    }

    public int totalSentBy(String src) {
        Integer a = index.get(src);
        if (a == null) return 0;
        int total = 0;
        for (int j = 0; j < devices.length; j++) total += matrix[a][j];
        return total;
    }

    public int totalReceivedBy(String dst) {
        Integer column = index.get(dst);
        if (column == null) return 0;
        int total = 0;
        for (int row = 0; row < devices.length; row++) total += matrix[row][column];
        return total;
    }

    public String getTopTalker() {
        if (devices.length == 0) return null;
        String top = devices[0];
        int highest = totalSentBy(top);
        for (int i = 1; i < devices.length; i++) {
            int sent = totalSentBy(devices[i]);
            if (sent > highest) {
                top = devices[i];
                highest = sent;
            }
        }
        return top;
    }

    public String[] getMostActiveDevices(int limit) {
        if (limit < 0) throw new IllegalArgumentException("Device limit cannot be negative.");
        int resultSize = Math.min(limit, devices.length);
        String[] sorted = getDevices();
        for (int i = 1; i < sorted.length; i++) {
            String device = sorted[i];
            int total = totalSentBy(device);
            int j = i - 1;
            while (j >= 0 && totalSentBy(sorted[j]) < total) {
                sorted[j + 1] = sorted[j];
                j--;
            }
            sorted[j + 1] = device;
        }
        String[] result = new String[resultSize];
        System.arraycopy(sorted, 0, result, 0, resultSize);
        return result;
    }

    public void clearTraffic() {
        for (int row = 0; row < matrix.length; row++) {
            for (int column = 0; column < matrix[row].length; column++) {
                matrix[row][column] = 0;
            }
        }
    }

    private void addDevice(String device) {
        if (device == null || device.trim().isEmpty()) {
            throw new IllegalArgumentException("Device address cannot be empty.");
        }
        if (index.containsKey(device)) return;
        int oldSize = devices.length;
        String[] expandedDevices = new String[oldSize + 1];
        System.arraycopy(devices, 0, expandedDevices, 0, oldSize);
        int[][] expandedMatrix = new int[oldSize + 1][oldSize + 1];
        for (int row = 0; row < oldSize; row++) {
            System.arraycopy(matrix[row], 0, expandedMatrix[row], 0, oldSize);
        }
        expandedDevices[oldSize] = device;
        devices = expandedDevices;
        matrix = expandedMatrix;
        index.put(device, oldSize);
    }

    public void print() {
        System.out.printf("%-14s", "From \\ To");
        for (String d : devices) System.out.printf("%-14s", d);
        System.out.println();
        for (int i = 0; i < devices.length; i++) {
            System.out.printf("%-14s", devices[i]);
            for (int j = 0; j < devices.length; j++) System.out.printf("%-14d", matrix[i][j]);
            System.out.println();
        }
    }
}