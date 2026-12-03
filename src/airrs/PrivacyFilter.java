package airrs;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PrivacyFilter automatically masks personal names, phone numbers, emails, and
 * social handles before any report text is published to the public Safety Feed.
 */
public class PrivacyFilter {
    private final Pattern phonePattern;
    private final Pattern emailPattern;
    private final Pattern handlePattern;
    private final Pattern honorificNamePattern;
    private final Pattern namedContextPattern;

    public PrivacyFilter() {
        this.phonePattern = Pattern.compile(
            "(\\+?63[\\s.-]?9\\d{2}[\\s.-]?\\d{3}[\\s.-]?\\d{4}|\\b09\\d{2}[\\s.-]?\\d{3}[\\s.-]?\\d{4}\\b|\\b(?:\\(\\d{2,3}\\)|\\d{3})[\\s.-]?\\d{3}[\\s.-]?\\d{4}\\b)"
        );
        this.emailPattern = Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b");
        this.handlePattern = Pattern.compile("(^|\\s)@[A-Za-z0-9_.]{2,30}\\b");
        this.honorificNamePattern = Pattern.compile(
            "\\b(?:Mr\\.?|Mrs\\.?|Ms\\.?|Sir|Ma['’]?am|Kuya|Ate|Mang|Aling)\\s+[A-Z][a-z]+(?:\\s+[A-Z][a-z]+){0,2}\\b"
        );
        this.namedContextPattern = Pattern.compile(
            "\\b(named|called|name\\s+is|si|ni)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+){0,2})\\b"
        );
    }

    public SanitizeResult sanitize(String rawText) {
        if (rawText == null || rawText.isEmpty()) {
            return new SanitizeResult("", 0);
        }

        int maskedCount = 0;
        String output = rawText;

        ReplacePass emailPass = replaceAllCount(emailPattern, output, m -> "[Email Masked]");
        output = emailPass.text;
        maskedCount += emailPass.count;

        ReplacePass phonePass = replaceAllCount(phonePattern, output, m -> "[Phone Masked]");
        output = phonePass.text;
        maskedCount += phonePass.count;

        ReplacePass handlePass = replaceAllCount(handlePattern, output, m -> m.group(1) + "[Handle Masked]");
        output = handlePass.text;
        maskedCount += handlePass.count;

        ReplacePass honorificPass = replaceAllCount(honorificNamePattern, output, m -> "[Name Masked]");
        output = honorificPass.text;
        maskedCount += honorificPass.count;

        ReplacePass namedPass = replaceAllCount(namedContextPattern, output, m -> m.group(1) + " [Name Masked]");
        output = namedPass.text;
        maskedCount += namedPass.count;

        return new SanitizeResult(output.trim(), maskedCount);
    }

    private interface MatchReplacer {
        String replace(Matcher matcher);
    }

    private static final class ReplacePass {
        final String text;
        final int count;

        ReplacePass(String text, int count) {
            this.text = text;
            this.count = count;
        }
    }

    private static ReplacePass replaceAllCount(Pattern pattern, String text, MatchReplacer replacer) {
        Matcher matcher = pattern.matcher(text);
        StringBuilder sb = new StringBuilder();
        int count = 0;
        while (matcher.find()) {
            count++;
            String rep = replacer.replace(matcher);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }
        matcher.appendTail(sb);
        return new ReplacePass(sb.toString(), count);
    }

    public static final class SanitizeResult {
        public final String sanitized;
        public final int maskedCount;

        public SanitizeResult(String sanitized, int maskedCount) {
            this.sanitized = sanitized;
            this.maskedCount = maskedCount;
        }
    }
}
