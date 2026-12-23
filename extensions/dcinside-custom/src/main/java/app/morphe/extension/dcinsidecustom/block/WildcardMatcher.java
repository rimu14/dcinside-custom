package app.morphe.extension.dcinsidecustom.block;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Pattern;

public final class WildcardMatcher {
    private static final ConcurrentMap<String, Pattern> WILDCARD_PATTERN_CACHE = new ConcurrentHashMap<>();

    private WildcardMatcher() {
    }

    public static boolean matchesAny(Iterable<?> blockedValues, String target) {
        if (blockedValues == null || target == null) {
            return false;
        }

        for (Object blockedValue : blockedValues) {
            if (!(blockedValue instanceof String)) {
                continue;
            }

            String pattern = (String) blockedValue;
            if (pattern.isEmpty()) {
                continue;
            }

            if (pattern.equals(target)) {
                return true;
            }

            if (containsWildcard(pattern) && matchesWildcard(pattern, target)) {
                return true;
            }
        }

        return false;
    }

    public static boolean containsOrWildcardMatch(String targetText, String pattern) {
        if (targetText == null || pattern == null || pattern.isEmpty()) {
            return false;
        }

        if (!containsWildcard(pattern)) {
            return targetText.contains(pattern);
        }

        return wildcardFind(pattern, targetText);
    }

    public static boolean isBlockedForCommentNotification(
            Object blockValues,
            String memo,
            String nickname,
            String userId,
            String ip
    ) {
        return false;
    }

    private static boolean containsWildcard(String pattern) {
        return pattern.indexOf('*') >= 0 || pattern.indexOf('?') >= 0;
    }

    private static boolean wildcardFind(String pattern, String text) {
        Pattern compiledPattern = WILDCARD_PATTERN_CACHE.computeIfAbsent(
                pattern,
                key -> Pattern.compile(wildcardToRegex(key))
        );
        return compiledPattern.matcher(text).find();
    }

    private static String wildcardToRegex(String pattern) {
        StringBuilder builder = new StringBuilder(pattern.length() * 2);
        for (int i = 0; i < pattern.length(); i++) {
            char character = pattern.charAt(i);
            switch (character) {
                case '*':
                    builder.append(".*");
                    break;
                case '?':
                    builder.append('.');
                    break;
                case '.':
                case '\\':
                case '+':
                case '(':
                case ')':
                case '[':
                case ']':
                case '{':
                case '}':
                case '^':
                case '$':
                case '|':
                    builder.append('\\').append(character);
                    break;
                default:
                    builder.append(character);
                    break;
            }
        }
        return builder.toString();
    }

    private static boolean matchesWildcard(String pattern, String value) {
        int patternIndex = 0;
        int valueIndex = 0;
        int starPatternIndex = -1;
        int starValueIndex = -1;

        while (valueIndex < value.length()) {
            if (patternIndex < pattern.length()) {
                char patternChar = pattern.charAt(patternIndex);
                if (patternChar == '?' || patternChar == value.charAt(valueIndex)) {
                    patternIndex++;
                    valueIndex++;
                    continue;
                }
                if (patternChar == '*') {
                    starPatternIndex = patternIndex++;
                    starValueIndex = valueIndex;
                    continue;
                }
            }

            if (starPatternIndex != -1) {
                patternIndex = starPatternIndex + 1;
                valueIndex = ++starValueIndex;
                continue;
            }

            return false;
        }

        while (patternIndex < pattern.length() && pattern.charAt(patternIndex) == '*') {
            patternIndex++;
        }

        return patternIndex == pattern.length();
    }
}
