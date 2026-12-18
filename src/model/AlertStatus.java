package model;

/** Valid alert workflow states; database values remain their uppercase names. */
public enum AlertStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    FALSE_POSITIVE
}
