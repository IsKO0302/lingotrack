package com.lingotrack.service;

/**
 * Result of adding a ready-made collection to a track.
 *
 * @param added     new words
 * @param completed words that were already there and received a missing picture, transcription, level or example
 */
public record PackReport(int added, int completed) {
}
