/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.preppal.studymate.http.Json;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Saves {@link ClientState} as a JSON file. Each client instance points at its own file (by
 * default {@code ~/.preppal/state.json}), which is how two instances on one machine can act as
 * two different students during testing.
 */
public class ClientStateStore {

  private final Path file;
  private final ObjectMapper json = Json.mapper();

  public ClientStateStore(Path file) {
    this.file = file;
  }

  /** Default location: {@code $PREPPAL_HOME/state.json}, else {@code ~/.preppal/state.json}. */
  public static ClientStateStore defaultLocation() {
    String home = System.getenv("PREPPAL_HOME");
    Path dir =
        home != null && !home.isBlank()
            ? Path.of(home)
            : Path.of(System.getProperty("user.home"), ".preppal");
    return new ClientStateStore(dir.resolve("state.json"));
  }

  public Path file() {
    return file;
  }

  /** Loads the saved state, or an empty state if nothing has been saved yet. */
  public ClientState load() {
    if (!Files.exists(file)) {
      return ClientState.empty();
    }
    try {
      return json.readValue(file.toFile(), ClientState.class);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read client state from " + file, e);
    }
  }

  /** Saves the state, replacing the file atomically so a crash never leaves half a file. */
  public void save(ClientState state) {
    try {
      Path parent = file.toAbsolutePath().getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
      json.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), state);
      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not save client state to " + file, e);
    }
  }
}
