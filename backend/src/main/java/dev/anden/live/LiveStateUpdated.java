package dev.anden.live;

/** Published every time a new {@link LiveState} replaces the previous one. */
public record LiveStateUpdated(LiveState state) {}
