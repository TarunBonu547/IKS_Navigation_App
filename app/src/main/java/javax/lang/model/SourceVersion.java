package javax.lang.model;

import java.util.HashSet;
import java.util.Set;
import java.util.Arrays;

/**
 * Compatibility stub for Android to prevent NoClassDefFoundError: SourceVersion.
 * This class shadows the missing Java Compiler API class required by GraphHopper's 
 * internal EncodedValue validation logic.
 */
public enum SourceVersion {
    RELEASE_0, RELEASE_1, RELEASE_2, RELEASE_3, RELEASE_4, RELEASE_5, RELEASE_6, 
    RELEASE_7, RELEASE_8, RELEASE_9, RELEASE_10, RELEASE_11, RELEASE_12, RELEASE_13;

    private static final Set<String> KEYWORDS = new HashSet<>(Arrays.asList(
        "abstract", "continue", "for", "new", "switch", "assert", "default", "if", "package", "synchronized",
        "boolean", "do", "goto", "private", "this", "break", "double", "implements", "protected", "throw",
        "byte", "else", "import", "public", "throws", "case", "enum", "instanceof", "return", "transient",
        "catch", "extends", "int", "short", "try", "char", "final", "interface", "static", "void",
        "class", "finally", "long", "strictfp", "volatile", "const", "float", "native", "super", "while",
        "true", "false", "null", "_", "var", "yield", "record", "sealed", "non-sealed", "permits"
    ));

    public static SourceVersion latest() {
        return RELEASE_13;
    }

    public static boolean isKeyword(CharSequence s) {
        return KEYWORDS.contains(s.toString());
    }

    public static boolean isIdentifier(CharSequence s) {
        String str = s.toString();
        if (str.isEmpty() || isKeyword(str)) return false;
        if (!Character.isJavaIdentifierStart(str.charAt(0))) return false;
        for (int i = 1; i < str.length(); i++) {
            if (!Character.isJavaIdentifierPart(str.charAt(i))) return false;
        }
        return true;
    }

    public static boolean isName(CharSequence s) {
        String str = s.toString();
        for (String part : str.split("\\.", -1)) {
            if (!isIdentifier(part)) return false;
        }
        return true;
    }
}
