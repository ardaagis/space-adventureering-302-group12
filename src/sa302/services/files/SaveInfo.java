package sa302.services.files;

import java.time.LocalDateTime;

/** One entry of the Load game list: the name the Player chose and when the game was saved. */
public record SaveInfo(String name, LocalDateTime savedAt) {}
