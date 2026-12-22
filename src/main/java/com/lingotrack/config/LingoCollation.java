package com.lingotrack.config;

import java.text.Collator;
import java.util.Locale;
import org.sqlite.Collation;

/**
 * Alphabetical order for ORDER BY. SQLite itself compares bytes and puts ç, ş and ı after z.
 * Never use it inside the schema: other programs could not open the file then.
 */
class LingoCollation extends Collation {

    static final String NAME = "LINGO";

    private static final Locale TURKISH = Locale.forLanguageTag("tr");

    private final Collator collator = turkishOrder();

    /** The Turkish rules of Java do not know Russian capital letters, so the size of the letters counts last. */
    @Override
    protected int xCompare(String first, String second) {
        int order = collator.compare(first.toLowerCase(TURKISH), second.toLowerCase(TURKISH));
        return order != 0 ? order : first.compareTo(second);
    }

    private static Collator turkishOrder() {
        Collator collator = Collator.getInstance(TURKISH);
        // without this Java puts the Russian letter ё after я
        collator.setDecomposition(Collator.CANONICAL_DECOMPOSITION);
        return collator;
    }
}
