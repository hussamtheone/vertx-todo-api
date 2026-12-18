package com.example.starter;

/**
 * Centralise la configuration de l'application.
 *
 * Les variables d'environnement ont la priorité sur les valeurs par défaut,
 * ce qui permet d'utiliser la même application en local et en production.
 */
public final class AppConfig {

  private AppConfig() {
    // Classe utilitaire : aucune instance nécessaire.
  }

  public static final int PORT = getInt("PORT", 9000);
  public static final String MONGO_URL =
      get("MONGO_URL", "mongodb://localhost:27017");
  public static final String MONGO_DATABASE =
      get("MONGO_DATABASE", "todos_db");
  public static final String CORS_ORIGIN =
      get("CORS_ORIGIN", "http://localhost:5173");

  private static String get(String name, String defaultValue) {
    String value = System.getenv(name);
    return value == null || value.isBlank() ? defaultValue : value.trim();
  }

  private static int getInt(String name, int defaultValue) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      return defaultValue;
    }

    try {
      int port = Integer.parseInt(value.trim());
      if (port < 1 || port > 65535) {
        throw new IllegalArgumentException(name + " doit être compris entre 1 et 65535.");
      }
      return port;
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(name + " doit être un nombre valide.", exception);
    }
  }
}
