package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

/**
 * Finds the words in a code or in the name of a class. The generated codes and the type in Problem Detail responses both
 * use it, so they split a name at the same places. For internal use only.
 */
public final class CodeWords {

    private CodeWords() {
    }

    /**
     * Puts the separator between the words, such as <code>User_Not_Found</code> for <code>UserNotFound</code>. An acronym
     * is one word: <code>SQLGrammar</code> becomes <code>SQL_Grammar</code>. It needs at least two capitals before the
     * next word, because otherwise <code>OAuth</code> would become <code>O_Auth</code>.
     */
    public static String separate(String text, String separator) {
        if (text.chars().noneMatch(Character::isLowerCase)) {
            // Something like HTTP2ERROR, where a capital does not start a word
            return text;
        }
        return text.replaceAll("([a-z0-9])([A-Z])", "$1" + separator + "$2")
                   .replaceAll("([A-Z]{2,})([A-Z][a-z])", "$1" + separator + "$2");
    }
}
