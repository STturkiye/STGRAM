package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.util.ArrayList;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.SettingsRegistryHelper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Full visual studio for TEStgram AI Pony Companions & Snowman Companion Mode.
 * Animated live Canvas previews, roles, friendship bond levels, mode selector, zero emojis.
 */
public class CompanionStudioFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_MODE = 2;
    private static final int ID_SPEECH_BUBBLES = 3;
    private static final int ID_RESET_POSITIONS = 4;
    private static final int ID_BEST_FRIEND_SUMMARY = 5;
    private static final int ID_PONY_BASE = 100;

    private static final String[] MODE_LABELS = {
            "Kardan Adam + Midilli Arkadaşı (Birlikte)",
            "Sadece Kardan Adam",
            "Sadece Midilli Arkadaşı",
            "Kapalı"
    };

    @Override
    public String getTitle() {
        return "Midilli ve Kardan Adam Arkadaşları";
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadList();
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        int activeId = Settings.getActivePonyId();
        PonyCompanionData.PonyProfile active = PonyCompanionData.getProfile(activeId);
        int mode = Settings.getCompanionMode();

        String[] modeBadges = {"BİRLİKTE", "KARDAN ADAM", "MİDİLLİ", "KAPALI"};
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_STAR,
                    "Canlı Sohbet Arkadaşları",
                    "Aktif: " + active.name + " (" + active.title + ") · Seviye " + PonyCompanionData.getBondLevel(activeId),
                    modeBadges[Math.max(0, Math.min(3, mode))],
                    0,
                    0
            )).setTransparent(true));
        }
        items.add(UItem.asShadow("Her karakterin kendine özgü animasyonu, konuşma tarzı, yapay zeka arkadaş rolü ve gerçek TEStgram yardımcı kısayolları vardır. Tamamen cihaz içinde çalışır."));

        items.add(UItem.asHeader("Sahne Ayarları"));
        UItem modeItem = UItem.asButton(ID_MODE, R.drawable.msg_theme, "Gösterim Modu", MODE_LABELS[Math.max(0, Math.min(3, mode))]);
        SettingsRegistryHelper.addLinkAliasForOption("companions", this, modeItem);
        items.add(modeItem);
        items.add(UItem.asCheck(ID_SPEECH_BUBBLES, "Akıllı Mini Konuşma Balonları").setChecked(Settings.getCompanionSpeechBubbles()));
        items.add(UItem.asButton(ID_RESET_POSITIONS, R.drawable.msg_reset, "Karakter Konumlarını Sıfırla"));
        PonyCompanionData.PonyProfile best = findBestFriend();
        items.add(UItem.asButton(ID_BEST_FRIEND_SUMMARY, R.drawable.msg_fave, "En Yakın Dost Özeti",
                best.name + " · Sv." + PonyCompanionData.getBondLevel(best.id)));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("6 Özgün Rol Arkadaşı (Seçmek İçin Dokun)"));
        if (ctx != null) {
            PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
            for (int i = 0; i < all.length; i++) {
                items.add(UItem.asCustom(ID_PONY_BASE + i, buildPonyCard(ctx, all[i], all[i].id == activeId)).setTransparent(true));
            }
        }
        items.add(UItem.asShadow("Sohbette karı parmağınla küreyebilir, karakterleri sürükleyip bırakabilir ve dokunarak çevrimdışı 4 işlem, yüzde, birim dönüştürme (km/cm/°C/kg), yazı tura, zar at, 4-4-4 nefes rehberi ve rol kısayollarını kullanabilirsin."));
    }

    private View buildPonyCard(Context ctx, final PonyCompanionData.PonyProfile p, final boolean selected) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(14), AndroidUtilities.dp(10));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        if (selected) {
            bg.setStroke(AndroidUtilities.dp(1.8f), Theme.getColor(Theme.key_featuredStickers_addButton));
        } else {
            bg.setStroke(Math.max(1, AndroidUtilities.dp(0.8f)), Theme.getColor(Theme.key_divider));
        }
        card.setBackground(bg);

        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(4), AndroidUtilities.dp(12), AndroidUtilities.dp(4));

        final PonyCompanionRenderer renderer = new PonyCompanionRenderer();
        final long startMs = System.currentTimeMillis();
        View avatar = new View(ctx) {
            @Override
            protected void onDraw(Canvas canvas) {
                float t = (System.currentTimeMillis() - startMs) / 1000.0f + p.id * 0.9f;
                float flap = p.hasWings ? (float) Math.sin(t * 5.2f) * 18f : 0f;
                renderer.drawPony(canvas, p, getWidth() * 0.5f, getHeight() * 0.90f, 0.86f, 1f, t, t * 2.2f, 0.25f, flap, 0f, 0f, 0f, selected ? 0.9f : 0.3f, false, false);
                if (getWindowVisibility() == View.VISIBLE) {
                    postInvalidateOnAnimation();
                }
            }
        };
        card.addView(avatar, LayoutHelper.createLinear(64, 64, 0, 0, 0, 12, 0));

        LinearLayout info = new LinearLayout(ctx);
        info.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView nameTv = new TextView(ctx);
        nameTv.setText(p.name);
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        nameTv.setTypeface(AndroidUtilities.bold());
        nameTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        top.addView(nameTv, LayoutHelper.createLinear(0, -2, 1f));

        if (selected) {
            TextView pill = new TextView(ctx);
            pill.setText("SEÇİLİ");
            pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 9.5f);
            pill.setTypeface(AndroidUtilities.bold());
            pill.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
            pill.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(2.5f), AndroidUtilities.dp(8), AndroidUtilities.dp(2.5f));
            GradientDrawable pbg = new GradientDrawable();
            pbg.setCornerRadius(AndroidUtilities.dp(8));
            pbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            pill.setBackground(pbg);
            top.addView(pill, LayoutHelper.createLinear(-2, -2));
        }
        info.addView(top, LayoutHelper.createLinear(-1, -2));

        TextView roleTv = new TextView(ctx);
        roleTv.setText(p.title + " · " + p.species);
        roleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        roleTv.setTypeface(AndroidUtilities.bold());
        roleTv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        info.addView(roleTv, LayoutHelper.createLinear(-1, -2, 0, 0, 1, 0, 0));

        TextView descTv = new TextView(ctx);
        descTv.setText(p.roleSummary);
        descTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.2f);
        descTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        info.addView(descTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 4));

        int lvl = PonyCompanionData.getBondLevel(p.id);
        int pct = PonyCompanionData.getBondProgressInLevel(p.id);
        ProgressBar pb = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(pct);
        int barColor = Theme.getColor(Theme.key_featuredStickers_addButton);
        pb.setProgressTintList(ColorStateList.valueOf(barColor));
        pb.setProgressBackgroundTintList(ColorStateList.valueOf(Theme.multAlpha(barColor, 0.20f)));
        info.addView(pb, LayoutHelper.createLinear(-1, 5));

        TextView bondTv = new TextView(ctx);
        bondTv.setText("Seviye " + lvl + "/10 · " + PonyCompanionData.getBondPerkStatus(p.id));
        bondTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f);
        bondTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        info.addView(bondTv, LayoutHelper.createLinear(-1, -2, 0, 0, 2, 0, 0));

        TextView previewBtn = new TextView(ctx);
        previewBtn.setText("Tanış ve Örnek Söz Gör");
        previewBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        previewBtn.setTypeface(AndroidUtilities.bold());
        previewBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        previewBtn.setPadding(0, AndroidUtilities.dp(4), 0, 0);
        previewBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Context dlgCtx = getParentActivity();
                if (dlgCtx == null) return;
                Settings.addPonyBondXp(p.id, 2);
                String sample = PonyCompanionData.pickContextualLine(p, "time")
                        + "\n\nYetenekler:\n• " + p.actionLabels[0]
                        + "\n• " + p.actionLabels[1]
                        + "\n• " + p.actionLabels[2]
                        + "\n• " + p.actionLabels[3]
                        + "\n\nİpucu: Sohbette bana \"25 * 4\" veya \"%20 500\" yazıp anında hesaplatabilirsin.";
                new AlertDialog.Builder(dlgCtx)
                        .setTitle(p.name + " · " + p.title)
                        .setMessage(sample)
                        .setPositiveButton("Tamam", null)
                        .show();
            }
        });
        info.addView(previewBtn, LayoutHelper.createLinear(-2, -2, 0, 0, 2, 0, 0));

        card.addView(info, LayoutHelper.createLinear(0, -2, 1f));
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Settings.setActivePonyId(p.id);
                if (Settings.getCompanionMode() == 1 || Settings.getCompanionMode() == 3) {
                    Settings.setCompanionMode(0);
                }
                reloadList();
                BulletinFactory.of(CompanionStudioFragment.this).createSimpleBulletin(
                        R.drawable.msg_fave,
                        p.name + " (" + p.title + ") seçildi!"
                ).show();
            }
        });
        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_MODE) {
            Context ctx = getParentActivity();
            if (ctx == null) return;
            int[] icons = {R.drawable.msg_fave, R.drawable.msg_theme, R.drawable.msg_fave, R.drawable.msg_clear};
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("Sohbet Arkadaşı Gösterim Modu", true);
            b.setItems(MODE_LABELS, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setCompanionMode(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_SPEECH_BUBBLES) {
            Settings.setCompanionSpeechBubbles(!Settings.getCompanionSpeechBubbles());
            reloadList();
        } else if (item.id == ID_RESET_POSITIONS) {
            Settings.setSnowmanPos(-1f, -1f);
            Settings.setPonyPos(-1f, -1f);
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_reset, "Kardan adam ve midilli konumları sıfırlandı").show();
        } else if (item.id == ID_BEST_FRIEND_SUMMARY) {
            Context ctx = getParentActivity();
            if (ctx == null) return;
            PonyCompanionData.PonyProfile best = findBestFriend();
            int totalXp = 0;
            PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < all.length; i++) {
                int xp = Settings.getPonyBondXp(all[i].id);
                totalXp += xp;
                sb.append("• ").append(all[i].name)
                        .append(": Seviye ").append(PonyCompanionData.getBondLevel(all[i].id))
                        .append(" (").append(xp).append(" XP)\n");
            }
            String msg = "En Yakın Dost: " + best.name + " (" + best.title + ")\n"
                    + "Durum: " + PonyCompanionData.getBondPerkStatus(best.id) + "\n"
                    + "Toplam Arkadaşlık Puanı: " + totalXp + " XP\n\n"
                    + sb.toString().trim();
            new AlertDialog.Builder(ctx)
                    .setTitle("En Yakın Dost Özeti")
                    .setMessage(msg)
                    .setPositiveButton("Tamam", null)
                    .show();
        }
    }

    private PonyCompanionData.PonyProfile findBestFriend() {
        PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
        PonyCompanionData.PonyProfile best = all[0];
        int maxXp = -1;
        for (int i = 0; i < all.length; i++) {
            int xp = Settings.getPonyBondXp(all[i].id);
            if (xp > maxXp) {
                maxXp = xp;
                best = all[i];
            }
        }
        return best;
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
