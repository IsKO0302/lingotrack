package com.lingotrack.domain;

/** Size of a picture that the user has added from a file. Its content is read only when it is shown. */
public record OwnPicture(ImageKey key, int width, int height, int bytes) {
}
