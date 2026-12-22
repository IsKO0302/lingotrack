package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.util.regex.Pattern;

/**
 * Short name of a picture: "categories/travel", inside the collection of one language "vocabulary/tr/kitap" or,
 * from a file of the user, "own/" and a checksum. Never a path or a web address.
 */
public record ImageKey(String value) {

    /** Folder of the pictures that show one thing. Each language has a folder of its own in it. */
    public static final String VOCABULARY = "vocabulary";
    /** Pictures that the user has added. */
    public static final String OWN = "own";

    private static final Pattern FORMAT = Pattern.compile("[a-z][a-z0-9-]*(/[a-z0-9][a-z0-9-]*){1,2}");

    public ImageKey {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new BusinessRuleException(BusinessError.IMAGE_KEY_INVALID);
        }
    }

    /** Pictures of categories and screens show many things at once, so they cannot explain a single word. */
    public boolean showsWord() {
        return isOwn() || value.startsWith(VOCABULARY + "/");
    }

    public boolean isOwn() {
        return folder().equals(OWN);
    }

    /** "vocabulary/tr" for "vocabulary/tr/kitap". */
    public String folder() {
        return value.substring(0, value.lastIndexOf('/'));
    }
}
