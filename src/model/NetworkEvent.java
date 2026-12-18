package model;

public class NetworkEvent {
    private final int id;
    private final String sourceIp;
    private final String destIp;
    private final EventType type;
    private final long bytes;
    private final long timestamp;

    public NetworkEvent(int id, String sourceIp, String destIp, EventType type, long bytes) {
        this(id, sourceIp, destIp, type, bytes, System.currentTimeMillis());
    }

    public NetworkEvent(int id, String sourceIp, String destIp, EventType type, long bytes, long timestamp) {
        this.id = id;
        this.sourceIp = sourceIp;
        this.destIp = destIp;
        this.type = type;
        this.bytes = bytes;
        this.timestamp = timestamp;
    }

    public int getId() { return id; }
    public String getSourceIp() { return sourceIp; }
    public String getDestIp() { return destIp; }
    public EventType getType() { return type; }
    public long getBytes() { return bytes; }
    public long getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return "Event#" + id + " [" + type + "] " + sourceIp + " -> " + destIp + " (" + bytes + " bytes)";
    }
}