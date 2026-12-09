package be.achzak.civicgrant.notifier.delivery;

public record Email(String to, String subject, String body) {}
