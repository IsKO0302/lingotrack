package com.lingotrack.service;

import com.lingotrack.domain.ImageKey;

/**
 * A picture that can be shown: an illustration shipped with the application or one added by the user.
 *
 * @param description Turkish text for people who cannot see the picture, empty for a picture of the user
 * @param width       width in pixels, so that a screen can reserve the place before the picture is loaded
 * @param height      height in pixels
 * @param bytes       size of the file
 */
public record ImageAsset(ImageKey key, String description, int width, int height, int bytes) {

    public ImageAsset describedAs(String other) {
        return new ImageAsset(key, other, width, height, bytes);
    }
}
