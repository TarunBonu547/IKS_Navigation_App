package javax.lang.model;

/**
 * Android compatibility stub for javax.lang.model.SourceVersion.
 * This satisfies GraphHopper 11.0's runtime dependency on SourceVersion.isKeyword()
 * which is missing from the Android SDK.
 */
public enum SourceVersion {
    RELEASE_0, RELEASE_1, RELEASE_2, RELEASE_3, RELEASE_4, RELEASE_5, RELEASE_6, RELEASE_7, RELEASE_8, RELEASE_9, RELEASE_10, RELEASE_11, RELEASE_12, RELEASE_13, RELEASE_14, RELEASE_15, RELEASE_16, RELEASE_17;

    public static boolean isKeyword(CharSequence s) {
        String name = s.toString();
        switch (name) {
            case "abstract": case "continue": case "for": case "new": case "switch":
            case "assert": case "default": case "if": case "package": case "synchronized":
            case "boolean": case "do": case "goto": case "private": case "this":
            case "break": case "double": case "implements": case "protected": case "throw":
            case "byte": case "else": case "import": case "public": case "throws":
            case "case": case "enum": case "instanceof": case "return": case "transient":
            case "catch": case "extends": case "int": case "short": case "try":
            case "char": case "final": case "interface": case "static": case "void":
            case "class": case "finally": case "long": case "strictfp": case "volatile":
            case "const": case "float": case "native": case "super": case "while":
            case "null": case "true": case "false": case "var": case "yield": case "record":
                return true;
            default:
                return false;
        }
    }

    public static boolean isIdentifier(CharSequence name) {
        String s = name.toString();
        if (s.isEmpty() || !Character.isJavaIdentifierStart(s.charAt(0)) || isKeyword(s)) {
            return false;
        }
        for (int i = 1; i < s.length(); i++) {
            if (!Character.isJavaIdentifierPart(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static SourceVersion latestSupported() {
        return RELEASE_17;
    }
}
