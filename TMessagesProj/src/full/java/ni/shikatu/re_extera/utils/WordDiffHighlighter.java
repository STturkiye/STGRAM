package ni.shikatu.re_extera.utils;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.StrikethroughSpan;
import java.util.ArrayList;
import org.telegram.ui.ActionBar.Theme;

/**
 * Kelime bazli LCS fark (word-level diff) vurgulayici.
 * Sifir sabit hex renk ve sifir ham Unicode emoji kuralina tam uyumludur.
 */
public final class WordDiffHighlighter {
    private static final int MAX_DIFF_CHARS = 4000;
    private static final long MAX_DP_CELLS = 250_000L;

    private static final int OP_EQUAL = 0;
    private static final int OP_DELETE = 1;
    private static final int OP_INSERT = 2;

    private WordDiffHighlighter() {}

    public static CharSequence buildDiff(CharSequence oldText, CharSequence newText) {
        final CharSequence safeNew = newText != null ? newText : "";
        if (oldText == null) {
            return new SpannableStringBuilder(safeNew);
        }

        final String oldStr = oldText.toString();
        final String newStr = safeNew.toString();

        if (oldStr.equals(newStr)) {
            return new SpannableStringBuilder(safeNew);
        }
        if (oldStr.length() > MAX_DIFF_CHARS || newStr.length() > MAX_DIFF_CHARS) {
            return new SpannableStringBuilder(safeNew);
        }

        try {
            final int delBgColor = Theme.multAlpha(Theme.getColor(Theme.key_text_RedRegular), 0.18f);
            final int addBgColor = Theme.multAlpha(Theme.getColor(Theme.key_avatar_backgroundGreen), 0.20f);

            if (oldStr.isEmpty()) {
                SpannableStringBuilder sb = new SpannableStringBuilder(newStr);
                if (!newStr.isEmpty() && !isAllWhitespace(newStr)) {
                    sb.setSpan(new BackgroundColorSpan(addBgColor), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                return sb;
            }
            if (newStr.isEmpty()) {
                SpannableStringBuilder sb = new SpannableStringBuilder(oldStr);
                if (!isAllWhitespace(oldStr)) {
                    sb.setSpan(new BackgroundColorSpan(delBgColor), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(new StrikethroughSpan(), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                return sb;
            }

            final ArrayList<String> oldTokens = tokenize(oldStr);
            final ArrayList<String> newTokens = tokenize(newStr);
            final int oldLen = oldTokens.size();
            final int newLen = newTokens.size();

            int prefix = 0;
            while (prefix < oldLen && prefix < newLen && oldTokens.get(prefix).equals(newTokens.get(prefix))) {
                prefix++;
            }

            int suffix = 0;
            while (suffix < (oldLen - prefix)
                    && suffix < (newLen - prefix)
                    && oldTokens.get(oldLen - 1 - suffix).equals(newTokens.get(newLen - 1 - suffix))) {
                suffix++;
            }

            final int m = oldLen - prefix - suffix;
            final int n = newLen - prefix - suffix;
            if (m == 0 && n == 0) {
                return new SpannableStringBuilder(safeNew);
            }
            if ((long) m * (long) n > MAX_DP_CELLS) {
                return new SpannableStringBuilder(safeNew);
            }

            final int[][] dp = new int[m + 1][n + 1];
            for (int i = m - 1; i >= 0; i--) {
                final String ot = oldTokens.get(prefix + i);
                final int[] row = dp[i];
                final int[] nextRow = dp[i + 1];
                for (int j = n - 1; j >= 0; j--) {
                    if (ot.equals(newTokens.get(prefix + j))) {
                        row[j] = nextRow[j + 1] + 1;
                    } else {
                        int down = nextRow[j];
                        int right = row[j + 1];
                        row[j] = down >= right ? down : right;
                    }
                }
            }

            final ArrayList<DiffOp> ops = new ArrayList<>(oldLen + newLen);
            for (int k = 0; k < prefix; k++) {
                appendOrMergeOp(ops, OP_EQUAL, oldTokens.get(k));
            }

            int i = 0;
            int j = 0;
            while (i < m || j < n) {
                if (i < m && j < n && oldTokens.get(prefix + i).equals(newTokens.get(prefix + j))) {
                    appendOrMergeOp(ops, OP_EQUAL, oldTokens.get(prefix + i));
                    i++;
                    j++;
                } else if (i < m && (j == n || dp[i + 1][j] >= dp[i][j + 1])) {
                    appendOrMergeOp(ops, OP_DELETE, oldTokens.get(prefix + i));
                    i++;
                } else {
                    appendOrMergeOp(ops, OP_INSERT, newTokens.get(prefix + j));
                    j++;
                }
            }

            for (int k = oldLen - suffix; k < oldLen; k++) {
                appendOrMergeOp(ops, OP_EQUAL, oldTokens.get(k));
            }

            return renderOps(ops, delBgColor, addBgColor);
        } catch (Throwable ignored) {
            return new SpannableStringBuilder(safeNew);
        }
    }

    private static void appendOrMergeOp(ArrayList<DiffOp> ops, int kind, String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (!ops.isEmpty()) {
            DiffOp last = ops.get(ops.size() - 1);
            if (last.kind == kind) {
                last.text.append(text);
                return;
            }
        }
        ops.add(new DiffOp(kind, text));
    }

    private static SpannableStringBuilder renderOps(ArrayList<DiffOp> ops, int delBgColor, int addBgColor) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        int prevNonEqualKind = OP_EQUAL;

        for (int idx = 0; idx < ops.size(); idx++) {
            DiffOp op = ops.get(idx);
            String chunk = op.text.toString();
            if (chunk.isEmpty()) {
                continue;
            }
            if (op.kind == OP_EQUAL) {
                out.append(chunk);
                prevNonEqualKind = OP_EQUAL;
                continue;
            }

            if (isAllWhitespace(chunk)) {
                if (chunk.indexOf('\n') >= 0) {
                    out.append('\n');
                } else if (out.length() > 0 && !Character.isWhitespace(out.charAt(out.length() - 1))) {
                    out.append(' ');
                }
                continue;
            }

            int startNonWs = 0;
            int len = chunk.length();
            while (startNonWs < len && Character.isWhitespace(chunk.charAt(startNonWs))) {
                startNonWs++;
            }
            int endNonWs = len;
            while (endNonWs > startNonWs && Character.isWhitespace(chunk.charAt(endNonWs - 1))) {
                endNonWs--;
            }

            String leadWs = chunk.substring(0, startNonWs);
            String core = chunk.substring(startNonWs, endNonWs);
            String trailWs = chunk.substring(endNonWs);

            if (!leadWs.isEmpty()) {
                out.append(leadWs);
            } else if (prevNonEqualKind != OP_EQUAL
                    && prevNonEqualKind != op.kind
                    && out.length() > 0
                    && !Character.isWhitespace(out.charAt(out.length() - 1))) {
                out.append(' ');
            }

            int spanStart = out.length();
            out.append(core);
            int spanEnd = out.length();

            if (spanEnd > spanStart) {
                if (op.kind == OP_DELETE) {
                    out.setSpan(new BackgroundColorSpan(delBgColor), spanStart, spanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new StrikethroughSpan(), spanStart, spanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else if (op.kind == OP_INSERT) {
                    out.setSpan(new BackgroundColorSpan(addBgColor), spanStart, spanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }

            if (!trailWs.isEmpty()) {
                out.append(trailWs);
            }
            prevNonEqualKind = op.kind;
        }
        return out;
    }

    private static ArrayList<String> tokenize(String input) {
        ArrayList<String> tokens = new ArrayList<>();
        int len = input.length();
        int i = 0;
        while (i < len) {
            char c = input.charAt(i);
            if (c == '\r') {
                if (i + 1 < len && input.charAt(i + 1) == '\n') {
                    i++;
                }
                tokens.add("\n");
                i++;
            } else if (c == '\n') {
                tokens.add("\n");
                i++;
            } else if (Character.isWhitespace(c)) {
                int start = i;
                while (i < len) {
                    char wc = input.charAt(i);
                    if (wc == '\n' || wc == '\r' || !Character.isWhitespace(wc)) {
                        break;
                    }
                    i++;
                }
                tokens.add(input.substring(start, i));
            } else {
                int start = i;
                while (i < len && !Character.isWhitespace(input.charAt(i))) {
                    i++;
                }
                tokens.add(input.substring(start, i));
            }
        }
        return tokens;
    }

    private static boolean isAllWhitespace(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isWhitespace(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static final class DiffOp {
        final int kind;
        final StringBuilder text;

        DiffOp(int kind, String initial) {
            this.kind = kind;
            this.text = new StringBuilder(initial);
        }
    }
}
