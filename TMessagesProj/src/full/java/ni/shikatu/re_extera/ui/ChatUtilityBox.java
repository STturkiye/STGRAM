package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.text.TextUtils;
import android.widget.FrameLayout;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

/**
 * In-Chat Daily Power Utility Box (Math Evaluator, Timestamp Formatter, Secure Password & UUID Generator).
 * Zero raw emojis, native Telegram BottomSheet, inserts straight into chat box or copies to clipboard.
 */
public final class ChatUtilityBox {
    private static final String PASS_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*?";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private ChatUtilityBox() {}

    public static void show(final ChatActivity chatActivity) {
        showInternal(chatActivity, chatActivity);
    }

    /**
     * Standalone launcher for Settings -> Geliştirici ve Mini Araçlar (copies results to clipboard).
     */
    public static void showStandalone(final org.telegram.ui.ActionBar.BaseFragment hostFragment) {
        showInternal(hostFragment, hostFragment instanceof ChatActivity ? (ChatActivity) hostFragment : null);
    }

    private static void showInternal(final org.telegram.ui.ActionBar.BaseFragment hostFragment, final ChatActivity chatActivity) {
        if (hostFragment == null || hostFragment.getParentActivity() == null) return;
        final Context ctx = hostFragment.getParentActivity();
        CharSequence[] items = {
                "Hızlı Hesap Makinesi (İfade Hesapla)",
                "Şu Anki Tarih ve Saat Damgası",
                "Unix Zaman Damgası (Epoch) Kopyala",
                "Güçlü Parola Üret (16 Karakter)",
                "6 Haneli Rastgele PIN / Kod Üret",
                "Rastgele UUID Üret"
        };
        int[] icons = {
                R.drawable.msg_calculator,
                R.drawable.msg_calendar2,
                R.drawable.msg_recent,
                R.drawable.msg_secret,
                R.drawable.msg_info,
                R.drawable.msg_copy
        };
        BottomSheet.Builder sheet = new BottomSheet.Builder(ctx, false, hostFragment.getResourceProvider());
        sheet.setTitle("Mini Araç Kutusu", true);
        sheet.setItems(items, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                switch (which) {
                    case 0:
                        showCalculator(hostFragment, chatActivity);
                        break;
                    case 1: {
                        String ts = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", new Locale("tr", "TR")).format(new Date());
                        insertOrCopy(hostFragment, chatActivity, ts, "Tarih/saat damgası: " + ts);
                        break;
                    }
                    case 2: {
                        String epoch = String.valueOf(System.currentTimeMillis() / 1000L);
                        AndroidUtilities.addToClipboard(epoch);
                        showCopy(hostFragment, "Unix epoch kopyalandı: " + epoch);
                        break;
                    }
                    case 3: {
                        String pass = generatePassword(16);
                        AndroidUtilities.addToClipboard(pass);
                        showCopy(hostFragment, "Güçlü parola kopyalandı: " + pass);
                        break;
                    }
                    case 4: {
                        int pin = 100000 + SECURE_RANDOM.nextInt(900000);
                        String code = String.valueOf(pin);
                        insertOrCopy(hostFragment, chatActivity, code, "6 haneli rastgele kod: " + code);
                        break;
                    }
                    case 5: {
                        String u = UUID.randomUUID().toString();
                        AndroidUtilities.addToClipboard(u);
                        showCopy(hostFragment, "UUID kopyalandı.");
                        break;
                    }
                }
            }
        });
        hostFragment.showDialog(sheet.create());
    }

    private static void showCalculator(final org.telegram.ui.ActionBar.BaseFragment hostFragment, final ChatActivity chatActivity) {
        final Context ctx = hostFragment.getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint("Örn: (2500 + 450) * 1.20");
        input.setSingleLine(true);

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Hızlı Hesap Makinesi")
                .setView(wrap)
                .setPositiveButton(chatActivity != null ? "Hesapla ve Ekle" : "Hesapla ve Kopyala", (d, w) -> {
                    String expr = input.getText().toString().trim().replace(",", ".");
                    if (expr.isEmpty()) return;
                    try {
                        double val = evalExpr(expr);
                        String formatted = (val == Math.rint(val) && Math.abs(val) < 1e15)
                                ? String.valueOf((long) val)
                                : String.format(Locale.US, "%.4f", val).replaceAll("0+$", "").replaceAll("\\.$", "");
                        insertOrCopy(hostFragment, chatActivity, expr + " = " + formatted, "Sonuç: " + formatted);
                    } catch (Throwable t) {
                        try {
                            BulletinFactory.of(hostFragment).createErrorBulletin("Geçersiz matematik ifadesi.").show();
                        } catch (Throwable ignored) {}
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private static void insertOrCopy(org.telegram.ui.ActionBar.BaseFragment hostFragment, ChatActivity chatActivity, String text, String bulletinMsg) {
        boolean inserted = false;
        try {
            if (chatActivity != null && chatActivity.getChatActivityEnterView() != null && chatActivity.getChatActivityEnterView().getEditField() != null) {
                CharSequence cur = chatActivity.getChatActivityEnterView().getFieldText();
                String next = TextUtils.isEmpty(cur) ? text : (cur.toString() + " " + text);
                chatActivity.getChatActivityEnterView().setFieldText(next);
                chatActivity.getChatActivityEnterView().openKeyboard();
                inserted = true;
            }
        } catch (Throwable ignored) {}
        if (!inserted) {
            AndroidUtilities.addToClipboard(text);
        }
        try {
            BulletinFactory.of(hostFragment).createSimpleBulletin(R.raw.info, inserted ? bulletinMsg : ("Panoya kopyalandı: " + text)).show();
        } catch (Throwable ignored) {}
    }

    private static void showCopy(org.telegram.ui.ActionBar.BaseFragment hostFragment, String msg) {
        try { BulletinFactory.of(hostFragment).createCopyBulletin(msg).show(); } catch (Throwable ignored) {}
    }

    private static String generatePassword(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(PASS_CHARS.charAt(SECURE_RANDOM.nextInt(PASS_CHARS.length())));
        }
        return sb.toString();
    }

    // Recursive-descent math evaluator (+, -, *, /, ^, parentheses)
    private static double evalExpr(final String str) {
        return new Object() {
            int pos = -1, ch;
            void nextChar() { ch = (++pos < str.length()) ? str.charAt(pos) : -1; }
            boolean eat(int charToEat) {
                while (ch == ' ') nextChar();
                if (ch == charToEat) { nextChar(); return true; }
                return false;
            }
            double parse() {
                nextChar();
                double x = parseExpression();
                if (pos < str.length()) throw new RuntimeException("Unexpected: " + (char) ch);
                return x;
            }
            double parseExpression() {
                double x = parseTerm();
                for (;;) {
                    if (eat('+')) x += parseTerm();
                    else if (eat('-')) x -= parseTerm();
                    else return x;
                }
            }
            double parseTerm() {
                double x = parseFactor();
                for (;;) {
                    if (eat('*') || eat('x') || eat('X')) x *= parseFactor();
                    else if (eat('/')) x /= parseFactor();
                    else return x;
                }
            }
            double parseFactor() {
                if (eat('+')) return parseFactor();
                if (eat('-')) return -parseFactor();
                double x;
                int startPos = this.pos;
                if (eat('(')) {
                    x = parseExpression();
                    if (!eat(')')) throw new RuntimeException("Missing )");
                } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                    while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                    x = Double.parseDouble(str.substring(startPos, this.pos));
                } else {
                    throw new RuntimeException("Unexpected: " + (char) ch);
                }
                if (eat('^')) x = Math.pow(x, parseFactor());
                return x;
            }
        }.parse();
    }
}
