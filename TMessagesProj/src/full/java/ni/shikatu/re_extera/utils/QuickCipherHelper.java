package ni.shikatu.re_extera.utils;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Local AES-256-GCM Password-Protected Text Encryptor / Decryptor (STGRAM_ENC:...).
 * Uses PBKDF2-HMAC-SHA256 (100,000 iterations) + random 16-byte salt + 12-byte IV.
 * 100% offline, zero raw Unicode emojis, pure Telegram Theme.key_* UI.
 */
public final class QuickCipherHelper {
    public static final String PREFIX = "STGRAM_ENC:";
    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int PBKDF2_ITERS = 100000;

    private QuickCipherHelper() {}

    public static boolean containsEncryptedPayload(String text) {
        return text != null && text.contains(PREFIX);
    }

    public static String extractPayload(String text) {
        if (text == null) return null;
        int idx = text.indexOf(PREFIX);
        if (idx < 0) return null;
        int end = idx + PREFIX.length();
        while (end < text.length()) {
            char c = text.charAt(end);
            if (Character.isWhitespace(c)) break;
            end++;
        }
        return text.substring(idx, end).trim();
    }

    public static String encrypt(String plainText, String password) throws Exception {
        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        SecureRandom sr = new SecureRandom();
        sr.nextBytes(salt);
        sr.nextBytes(iv);

        SecretKeySpec key = deriveKey(password, salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
        byte[] ct = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

        ByteBuffer bb = ByteBuffer.allocate(1 + SALT_LEN + IV_LEN + ct.length);
        bb.put((byte) 1);
        bb.put(salt);
        bb.put(iv);
        bb.put(ct);
        return PREFIX + Base64.encodeToString(bb.array(), Base64.NO_WRAP);
    }

    public static String decrypt(String token, String password) throws Exception {
        String payload = extractPayload(token);
        if (payload == null || !payload.startsWith(PREFIX)) {
            throw new IllegalArgumentException("Geçersiz şifreli metin biçimi");
        }
        byte[] raw = Base64.decode(payload.substring(PREFIX.length()), Base64.DEFAULT);
        if (raw.length < 1 + SALT_LEN + IV_LEN + 16 || raw[0] != 1) {
            throw new IllegalArgumentException("Bozuk veya desteklenmeyen veri");
        }
        ByteBuffer bb = ByteBuffer.wrap(raw);
        bb.get(); // version
        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        bb.get(salt);
        bb.get(iv);
        byte[] ct = new byte[bb.remaining()];
        bb.get(ct);

        SecretKeySpec key = deriveKey(password, salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
        byte[] pt = cipher.doFinal(ct);
        return new String(pt, StandardCharsets.UTF_8);
    }

    private static SecretKeySpec deriveKey(String password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERS, 256);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] keyBytes = skf.generateSecret(spec).getEncoded();
            return new SecretKeySpec(keyBytes, "AES");
        } finally {
            spec.clearPassword();
        }
    }

    public static void showEncryptSheet(final BaseFragment fragment) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        final Context ctx = fragment.getParentActivity();
        final BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, fragment.getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView title = new TextView(ctx);
        title.setText("AES-256-GCM Metin Şifreleyici");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(title, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 4));

        TextView sub = new TextView(ctx);
        sub.setText("Parolalı şifreli mesaj oluştur; karşı taraf TEStgram mesaj menüsünden \"Şifreli Metni Çöz\" ile anında okuyabilir.");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        sub.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        root.addView(sub, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        final EditText msgEt = createStyledInput(ctx, "Şifrelenecek gizli metin...", false);
        msgEt.setMinLines(2);
        msgEt.setMaxLines(5);
        root.addView(msgEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final EditText passEt = createStyledInput(ctx, "Ortak parola (en az 4 karakter)...", true);
        root.addView(passEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView btn = new TextView(ctx);
        btn.setText("Şifrele ve Panoya Kopyala");
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(AndroidUtilities.bold());
        btn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        btn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable bbg = new GradientDrawable();
        bbg.setCornerRadius(AndroidUtilities.dp(12));
        bbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        btn.setBackground(bbg);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String plain = msgEt.getText().toString();
                String pass = passEt.getText().toString();
                if (plain.trim().isEmpty()) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.drawable.msg_info, "Şifrelenecek metni yaz").show();
                    return;
                }
                if (pass.length() < 4) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.drawable.msg_secret, "Parola en az 4 karakter olmalı").show();
                    return;
                }
                try {
                    String enc = encrypt(plain, pass);
                    if (AndroidUtilities.addToClipboard(enc)) {
                        ClipboardAutoClearHelper.scheduleIfEnabled(ctx, enc);
                        if (ref[0] != null) ref[0].dismiss();
                        BulletinFactory.of(fragment).createCopyBulletin("Şifreli mesaj kopyalandı (sohbete yapıştırabilirsin)").show();
                    }
                } catch (Throwable e) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.drawable.msg_info, "Şifreleme hatası: " + e.getMessage()).show();
                }
            }
        });
        root.addView(btn, LayoutHelper.createLinear(-1, 46));

        builder.setCustomView(root);
        ref[0] = builder.create();
        fragment.showDialog(ref[0]);
    }

    public static void showDecryptSheet(final BaseFragment fragment, final String rawText) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        final Context ctx = fragment.getParentActivity();
        final BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, fragment.getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView title = new TextView(ctx);
        title.setText("Şifreli Metni Çöz (AES-256-GCM)");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(title, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final EditText passEt = createStyledInput(ctx, "Çözme parolasını gir...", true);
        root.addView(passEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView btn = new TextView(ctx);
        btn.setText("Metni Çöz");
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(AndroidUtilities.bold());
        btn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        btn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable bbg = new GradientDrawable();
        bbg.setCornerRadius(AndroidUtilities.dp(12));
        bbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        btn.setBackground(bbg);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String pass = passEt.getText().toString();
                if (pass.isEmpty()) return;
                try {
                    final String plain = decrypt(rawText, pass);
                    if (ref[0] != null) ref[0].dismiss();
                    new AlertDialog.Builder(ctx)
                            .setTitle("Çözülen Gizli Mesaj")
                            .setMessage(plain)
                            .setPositiveButton("Tamam", null)
                            .setNeutralButton("Kopyala", new AlertDialog.OnButtonClickListener() {
                                @Override
                                public void onClick(AlertDialog dialog, int which) {
                                    if (AndroidUtilities.addToClipboard(plain)) {
                                        ClipboardAutoClearHelper.scheduleIfEnabled(ctx, plain);
                                        BulletinFactory.of(fragment).createCopyBulletin("Çözülen metin kopyalandı").show();
                                    }
                                }
                            })
                            .show();
                } catch (Throwable e) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.drawable.msg_secret, "Parola hatalı veya veri bozuk").show();
                }
            }
        });
        root.addView(btn, LayoutHelper.createLinear(-1, 46));

        builder.setCustomView(root);
        ref[0] = builder.create();
        fragment.showDialog(ref[0]);
    }

    private static EditText createStyledInput(Context ctx, String hint, boolean password) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        et.setInputType(password
                ? (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)
                : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(12));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(bg);
        return et;
    }
}
